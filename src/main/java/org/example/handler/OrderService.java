package org.example.handler;

import org.example.domain.*;
import org.example.outbound.BudgetClient;
import org.example.persistence.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    private final Rule rule;
    private final OrderJpaRepository orders;
    private final CatalogProductJpaRepository products;
    private final OrderNotifier notifier;
    private final BudgetClient budgetClient;
    private final AtomicInteger keySeq = new AtomicInteger(1001);

    public OrderService(
            Rule rule,
            OrderJpaRepository orders,
            CatalogProductJpaRepository products,
            OrderNotifier notifier,
            BudgetClient budgetClient
    ) {
        this.rule = rule;
        this.orders = orders;
        this.products = products;
        this.notifier = notifier;
        this.budgetClient = budgetClient;
    }

    @Transactional(readOnly = true)
    public List<Order> listForActor(String username, boolean isStaff) {
        List<OrderEntity> rows = isStaff
                ? orders.findAllByOrderByUpdatedAtDesc()
                : orders.findAllByOwnerUsernameOrderByUpdatedAtDesc(username);
        return rows.stream().map(OrderMapper::toDomain).toList();
    }

    @Transactional(readOnly = true)
    public Optional<Order> getActiveCart(String ownerUsername) {
        return orders.findFirstByOwnerUsernameAndStatus(ownerUsername, OrderStatus.CART)
                .map(OrderMapper::toDomain);
    }

    @Transactional
    public Order addProductToCart(String ownerUsername, UUID productId, int quantity) {
        CatalogProductEntity product = products.findById(productId)
                .orElseThrow(() -> new ProductNotFound(productId));
        if (!product.isInStock()) {
            throw new IllegalStateException("product " + product.getName() + " is out of stock");
        }

        Instant now = Instant.now();
        OrderEntity cart = orders.findFirstByOwnerUsernameAndStatus(ownerUsername, OrderStatus.CART)
                .orElse(null);

        if (cart == null) {
            rule.check(OrderStatus.CATALOG, OrderStatus.CART);
            String businessKey = nextBusinessKey();
            cart = new OrderEntity(
                    UUID.randomUUID(),
                    businessKey,
                    ownerUsername,
                    OrderStatus.CART,
                    product.getName() + " (x" + quantity + ")",
                    "Marketplace cart for " + ownerUsername,
                    null,
                    BigDecimal.ZERO,
                    now,
                    now
            );
            cart.getItems().add(new OrderItemEntity(
                    UUID.randomUUID(), cart, product.getId(), product.getSku(),
                    product.getName(), product.getPrice(), quantity
            ));
        } else {
            OrderItemEntity existing = cart.getItems().stream()
                    .filter(i -> i.getProductId().equals(productId))
                    .findFirst()
                    .orElse(null);
            if (existing != null) {
                existing.setQuantity(existing.getQuantity() + quantity);
            } else {
                cart.getItems().add(new OrderItemEntity(
                        UUID.randomUUID(), cart, product.getId(), product.getSku(),
                        product.getName(), product.getPrice(), quantity
                ));
            }
        }

        recalculateSummary(cart, now);
        return OrderMapper.toDomain(orders.save(cart));
    }

    @Transactional
    public Optional<Order> updateCartItemQuantity(String ownerUsername, UUID productId, int quantity) {
        OrderEntity cart = orders.findFirstByOwnerUsernameAndStatus(ownerUsername, OrderStatus.CART)
                .orElseThrow(() -> new OrderNotFound(UUID.randomUUID()));
        if (quantity <= 0) {
            cart.getItems().removeIf(i -> i.getProductId().equals(productId));
        } else {
            cart.getItems().stream()
                    .filter(i -> i.getProductId().equals(productId))
                    .findFirst()
                    .ifPresent(i -> i.setQuantity(quantity));
        }
        if (cart.getItems().isEmpty()) {
            orders.delete(cart);
            return Optional.empty();
        }
        recalculateSummary(cart, Instant.now());
        return Optional.of(OrderMapper.toDomain(orders.save(cart)));
    }

    @Transactional
    public Order register(UUID id, String businessKey, String ownerUsername, String title, String description) {
        String key = new OrderId(businessKey).value();
        if (orders.existsByBusinessKey(key)) {
            throw new DuplicateOrder(key);
        }
        Instant now = Instant.now();
        OrderEntity entity = new OrderEntity(
                id, key, ownerUsername, OrderStatus.CART, title, description,
                null, BigDecimal.ZERO, now, now
        );
        Order saved = OrderMapper.toDomain(orders.save(entity));
        notifyAfterCommit(key);
        return saved;
    }

    @Transactional(readOnly = true)
    public Order getForActor(UUID id, String username, boolean isStaff) {
        OrderEntity entity = orders.findWithItemsById(id).orElseThrow(() -> new OrderNotFound(id));
        if (!isStaff && !entity.getOwnerUsername().equals(username)) {
            throw new ForbiddenAction("you can only view your own orders");
        }
        return OrderMapper.toDomain(entity);
    }

    @Transactional
    public Order updateDetails(UUID id, String username, String title, String description, String deliveryAddress) {
        OrderEntity entity = orders.findWithItemsById(id).orElseThrow(() -> new OrderNotFound(id));
        if (!entity.getOwnerUsername().equals(username)) {
            throw new ForbiddenAction("you can only edit your own orders");
        }
        if (entity.getStatus() != OrderStatus.CART) {
            throw new IllegalStateException("only CART orders can be updated; current status is " + entity.getStatus());
        }
        entity.setTitle(title);
        entity.setDescription(description);
        if (deliveryAddress != null) {
            entity.setDeliveryAddress(deliveryAddress.trim());
        }
        entity.setUpdatedAt(Instant.now());
        return OrderMapper.toDomain(orders.save(entity));
    }

    @Transactional
    public void delete(UUID id, String username) {
        OrderEntity entity = orders.findById(id).orElseThrow(() -> new OrderNotFound(id));
        if (!entity.getOwnerUsername().equals(username)) {
            throw new ForbiddenAction("you can only delete your own orders");
        }
        if (entity.getStatus() != OrderStatus.CART) {
            throw new IllegalStateException("only CART orders can be deleted; current status is " + entity.getStatus());
        }
        orders.delete(entity);
    }

    @Transactional
    public Order pay(UUID id, String username, String deliveryAddress) {
        OrderEntity entity = orders.findWithItemsById(id).orElseThrow(() -> new OrderNotFound(id));
        if (!entity.getOwnerUsername().equals(username)) {
            throw new ForbiddenAction("you can only pay for your own orders");
        }
        if (entity.getStatus() == OrderStatus.PAID) {
            return OrderMapper.toDomain(entity);
        }
        rule.check(entity.getStatus(), OrderStatus.PAID);
        String resolvedAddress = deliveryAddress != null ? deliveryAddress.trim()
                : (entity.getDeliveryAddress() != null ? entity.getDeliveryAddress().trim() : "");
        if (resolvedAddress.isBlank()) {
            throw new IllegalArgumentException("deliveryAddress is required before payment");
        }
        budgetClient.checkBudget(entity.getBusinessKey());
        entity.setDeliveryAddress(resolvedAddress);
        entity.setStatus(OrderStatus.PAID);
        entity.setUpdatedAt(Instant.now());
        Order saved = OrderMapper.toDomain(orders.save(entity));
        notifyAfterCommit(entity.getBusinessKey());
        return saved;
    }

    @Transactional
    public Order ship(UUID id, String clerkUsername) {
        OrderEntity entity = orders.findWithItemsById(id).orElseThrow(() -> new OrderNotFound(id));
        if (entity.getStatus() == OrderStatus.SHIPPED) {
            return OrderMapper.toDomain(entity);
        }
        rule.check(entity.getStatus(), OrderStatus.SHIPPED);
        entity.setStatus(OrderStatus.SHIPPED);
        entity.setShippedBy(clerkUsername);
        entity.setUpdatedAt(Instant.now());
        return OrderMapper.toDomain(orders.save(entity));
    }

    @Transactional
    public Order deliver(UUID id, String managerUsername) {
        OrderEntity entity = orders.findWithItemsById(id).orElseThrow(() -> new OrderNotFound(id));
        if (entity.getStatus() == OrderStatus.DELIVERED) {
            return OrderMapper.toDomain(entity);
        }
        rule.check(entity.getStatus(), OrderStatus.DELIVERED);
        entity.setStatus(OrderStatus.DELIVERED);
        entity.setDeliveredBy(managerUsername);
        entity.setUpdatedAt(Instant.now());
        return OrderMapper.toDomain(orders.save(entity));
    }

    private String nextBusinessKey() {
        String candidate;
        do {
            candidate = "ORD-" + keySeq.getAndIncrement();
        } while (orders.existsByBusinessKey(candidate));
        return candidate;
    }

    private static void recalculateSummary(OrderEntity cart, Instant now) {
        BigDecimal total = cart.getItems().stream()
                .map(i -> i.getUnitPrice().multiply(BigDecimal.valueOf(i.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        int count = cart.getItems().stream().mapToInt(OrderItemEntity::getQuantity).sum();
        String first = cart.getItems().get(0).getName();
        String title = cart.getItems().size() == 1
                ? first + " (x" + cart.getItems().get(0).getQuantity() + ")"
                : first + " + " + (cart.getItems().size() - 1) + " more (" + count + " items)";
        cart.setTotalAmount(total);
        cart.setTitle(title);
        cart.setUpdatedAt(now);
    }

    private void notifyAfterCommit(String businessKey) {
        Runnable notify = () -> {
            try {
                notifier.registered(businessKey);
            } catch (DownstreamUnavailable ex) {
                log.info("correlationId={} downstream unavailable", CorrelationIds.current());
            } catch (DownstreamRejected ex) {
                log.info("correlationId={} notifier failed", CorrelationIds.current());
            }
        };
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    notify.run();
                }
            });
        } else {
            notify.run();
        }
    }
}

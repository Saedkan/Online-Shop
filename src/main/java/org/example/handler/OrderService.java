package org.example.handler;

import org.example.domain.*;
import org.example.outbound.BudgetClient;
import org.example.persistence.OrderJpa;
import org.example.security.Roles;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.UUID;

@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);
    private final BudgetClient budgetClient;

    private final Rule rule;
    private final OrderJpa orders;
    private final OrderNotifier notifier;

    public OrderService(Rule rule, OrderJpa orders, OrderNotifier notifier, BudgetClient budgetClient) {
        this.rule = rule;
        this.orders = orders;
        this.notifier = notifier;
        this.budgetClient = budgetClient;
    }

    public OrderStatus move(OrderStatus from, OrderStatus to) {
        rule.check(from, to);
        return to;
    }

    @Transactional
    public Order register(UUID id, String businessKey, String title, String description) {
        String key = new OrderId(businessKey).value();
        orders.insert(id, key, OrderStatus.CART, title, description);
        notifyAfterCommit(key);
        return new Order(id, key, OrderStatus.CART, title, description);
    }

    /**
     * Notification is a side effect. The row is already stored (or about to commit).
     * A timeout or a rejection is logged and does not change CART or the 201.
     * A duplicate key throws before this runs, so the same registration is not sent twice.
     */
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

    @Transactional(readOnly = true)
    public Order get(UUID id) {
        return orders.find(id).orElseThrow(() -> new OrderNotFound(id));
    }

    @Transactional
    public Order update(UUID id, String title, String description) {
        Order current = orders.find(id).orElseThrow(() -> new OrderNotFound(id));
        requireCart(current, "updated");
        return orders.updateDetails(id, title, description);
    }

    @Transactional
    public void delete(UUID id) {
        Order current = orders.find(id).orElseThrow(() -> new OrderNotFound(id));
        requireCart(current, "deleted");
        orders.delete(id);
        log.info("order {} deleted ({})", id, current.businessKey());
    }

    @PreAuthorize("hasRole('" + Roles.MANAGER + "')")
    @Transactional
    public Order pay(UUID id, String actor) {
        Order order = orders.find(id).orElseThrow(() -> new OrderNotFound(id));

        if (order.status() == OrderStatus.PAID) {
            return order; // или бросить InvalidTransition
        }

        // 1. Проверяем бизнес-правило перехода (CART -> PAID)
        rule.check(order.status(), OrderStatus.PAID);

        budgetClient.checkBudget(order.businessKey());

        // 2. Обновляем статус в базе (метод void)
        orders.updateStatus(id, OrderStatus.PAID);
        log.info("correlationId={} order {} paid", CorrelationIds.current(), order.id());


        // 4. Возвращаем обновлённый Order (собираем вручную)
        return new Order(
                order.id(),
                order.businessKey(),
                OrderStatus.PAID,
                order.title(),
                order.description()
        );
    }

    private static void requireCart(Order order, String action) {
        if (order.status() != OrderStatus.CART) {
            // Возвращаем IllegalStateException, чтобы тесты прошли
            throw new IllegalStateException(
                    "only CART orders can be " + action + "; current status is " + order.status()
            );
        }
    }

    @Transactional
    public void insertTwice(String businessKey) {
        String key = new OrderId(businessKey).value();
        orders.insert(UUID.randomUUID(), key, OrderStatus.CART, "First attempt", "First note");
        orders.insert(UUID.randomUUID(), key, OrderStatus.CART, "Second attempt", "Second note");
    }
}
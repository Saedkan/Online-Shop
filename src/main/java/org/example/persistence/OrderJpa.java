package org.example.persistence;

import org.example.domain.Order;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
public class OrderJpa {

    private final OrderJpaRepository repo;

    public OrderJpa(OrderJpaRepository repo) {
        this.repo = repo;
    }

    public Optional<Order> findById(UUID id) {
        return repo.findWithItemsById(id).map(OrderMapper::toDomain);
    }

    public List<Order> findAll() {
        return repo.findAllByOrderByUpdatedAtDesc().stream()
                .map(OrderMapper::toDomain)
                .toList();
    }

    public boolean existsByBusinessKey(String businessKey) {
        return repo.existsByBusinessKey(businessKey);
    }
}

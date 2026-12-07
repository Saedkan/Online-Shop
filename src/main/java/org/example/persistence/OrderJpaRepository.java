package org.example.persistence;

import org.example.domain.OrderStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OrderJpaRepository extends JpaRepository<OrderEntity, UUID> {

    @EntityGraph(attributePaths = "items")
    Optional<OrderEntity> findWithItemsById(UUID id);

    @EntityGraph(attributePaths = "items")
    Optional<OrderEntity> findFirstByOwnerUsernameAndStatus(String ownerUsername, OrderStatus status);

    @EntityGraph(attributePaths = "items")
    List<OrderEntity> findAllByOwnerUsernameOrderByUpdatedAtDesc(String ownerUsername);

    @EntityGraph(attributePaths = "items")
    List<OrderEntity> findAllByOrderByUpdatedAtDesc();

    boolean existsByBusinessKey(String businessKey);
}

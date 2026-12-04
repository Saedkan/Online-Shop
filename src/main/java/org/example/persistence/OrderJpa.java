package org.example.persistence;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceException;
import org.example.domain.DuplicateOrder;
import org.example.domain.Order;
import org.example.domain.OrderNotFound;
import org.example.domain.OrderStatus;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;

import java.sql.SQLException;
import java.util.Optional;
import java.util.UUID;

/**
 * Persistence adapter on top of JPA/Hibernate. The entity never leaves this class:
 * callers get the domain record Order.
 */
@Repository
public class OrderJpa {

    private static final String UNIQUE_VIOLATION = "23505";

    private final OrderJpaRepository repository;
    private final EntityManager em;

    public OrderJpa(OrderJpaRepository repository, EntityManager em) {
        this.repository = repository;
        this.em = em;
    }

    /** Throws DuplicateOrder (unchecked) when business_key already exists. */
    public void insert(UUID id, String businessKey, OrderStatus status, String title, String description) {
        try {
            // persist + flush: the INSERT must run now, not at commit,
            // otherwise the duplicate would escape this try/catch.
            em.persist(new OrderEntity(id, businessKey, status, title, description));
            em.flush();
        } catch (PersistenceException | DataIntegrityViolationException ex) {
            // Inside this class the exception is still Hibernate's own (a PersistenceException):
            // Spring converts it to DataIntegrityViolationException only after it leaves the
            // @Repository. Both are caught so it works either way.
            // Only a unique violation (SQLState 23505) is a duplicate.
            // A CHECK or NOT NULL violation must not look like one.
            if (isUniqueViolation(ex)) {
                throw new DuplicateOrder(businessKey);
            }
            throw ex;
        }
    }

    /** Read by the UUID primary key. Does not change anything. */
    public Optional<Order> find(UUID id) {
        return repository.findById(id).map(OrderJpa::toDomain);
    }

    /**
     * Changes the status of an existing row. Must run inside the caller's transaction:
     * the entity is managed, so Hibernate writes the UPDATE when that transaction commits.
     */
    public void updateStatus(UUID id, OrderStatus status) {
        OrderEntity entity = repository.findById(id).orElseThrow(() -> new OrderNotFound(id));
        entity.setStatus(status);
    }

    /** Persist a new title. Caller already checked the order may still be edited. */
    public Order updateDetails(UUID id, String title, String description) {
        OrderEntity entity = repository.findById(id).orElseThrow();
        entity.setTitle(title);
        entity.setDescription(description);
        em.flush();
        return toDomain(entity);
    }

    /** Hard delete by UUID. Caller already checked the order may be removed. */
    public void delete(UUID id) {
        repository.deleteById(id);
        em.flush();
    }

    public int count(String businessKey) {
        return repository.countByBusinessKey(businessKey);
    }

    /** Enum column -> enum. Unknown text makes Hibernate throw, it never becomes a new status. */
    public Optional<OrderStatus> findStatus(String businessKey) {
        return repository.findByBusinessKey(businessKey).map(OrderEntity::getStatus);
    }

    private static Order toDomain(OrderEntity e) {
        return new Order(e.getId(), e.getBusinessKey(), e.getStatus(), e.getTitle(), e.getDescription());
    }

    private static boolean isUniqueViolation(Throwable ex) {
        Throwable current = ex;

        while (current != null) {
            if (current instanceof SQLException sqlException
                    && UNIQUE_VIOLATION.equals(sqlException.getSQLState())) {
                return true;
            }

            current = current.getCause();
        }

        return false;
    }
}

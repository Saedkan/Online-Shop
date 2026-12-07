package org.example.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface CatalogProductJpaRepository extends JpaRepository<CatalogProductEntity, UUID> {
    Optional<CatalogProductEntity> findBySku(String sku);
}

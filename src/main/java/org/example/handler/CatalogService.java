package org.example.handler;

import org.example.domain.CatalogProduct;
import org.example.domain.DuplicateSku;
import org.example.domain.ProductNotFound;
import org.example.persistence.CatalogProductEntity;
import org.example.persistence.CatalogProductJpaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class CatalogService {

    private final CatalogProductJpaRepository products;

    public CatalogService(CatalogProductJpaRepository products) {
        this.products = products;
    }

    @Transactional(readOnly = true)
    public List<CatalogProduct> listAll() {
        return products.findAll().stream()
                .map(CatalogService::toDomain)
                .toList();
    }

    @Transactional
    public CatalogProduct create(String sku, String name, String category, BigDecimal price,
                                 String description, String imageUrl, boolean inStock) {
        String cleanSku = sku.trim();
        if (products.findBySku(cleanSku).isPresent()) {
            throw new DuplicateSku(cleanSku);
        }
        validateImageUrl(imageUrl);
        CatalogProductEntity entity = new CatalogProductEntity(
                UUID.randomUUID(),
                cleanSku,
                name.trim(),
                category.trim(),
                price,
                description.trim(),
                imageUrl == null ? "" : imageUrl.trim(),
                inStock,
                Instant.now()
        );
        return toDomain(products.save(entity));
    }

    @Transactional
    public CatalogProduct update(UUID id, String sku, String name, String category, BigDecimal price,
                                 String description, String imageUrl, boolean inStock) {
        CatalogProductEntity entity = products.findById(id)
                .orElseThrow(() -> new ProductNotFound(id));
        String cleanSku = sku.trim();
        products.findBySku(cleanSku).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new DuplicateSku(cleanSku);
            }
        });
        validateImageUrl(imageUrl);
        entity.setSku(cleanSku);
        entity.setName(name.trim());
        entity.setCategory(category.trim());
        entity.setPrice(price);
        entity.setDescription(description.trim());
        entity.setImageUrl(imageUrl == null ? "" : imageUrl.trim());
        entity.setInStock(inStock);
        return toDomain(products.save(entity));
    }

    private static void validateImageUrl(String raw) {
        if (raw == null || raw.isBlank()) {
            return;
        }
        String trimmed = raw.trim();
        if (trimmed.startsWith("/src/assets/images/")) {
            return;
        }
        try {
            URI uri = URI.create(trimmed);
            String scheme = uri.getScheme();
            if (!"http".equalsIgnoreCase(scheme) && !"https".equalsIgnoreCase(scheme)) {
                throw new IllegalArgumentException("imageUrl must use http://, https://, or /src/assets/images/");
            }
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("imageUrl is not valid");
        }
    }

    private static CatalogProduct toDomain(CatalogProductEntity e) {
        return new CatalogProduct(
                e.getId(),
                e.getSku(),
                e.getName(),
                e.getCategory(),
                e.getPrice(),
                e.getDescription(),
                e.getImageUrl(),
                e.isInStock(),
                e.getCreatedAt()
        );
    }
}

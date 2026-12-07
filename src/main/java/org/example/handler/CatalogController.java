package org.example.handler;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.example.domain.CatalogProduct;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/catalog")
@Tag(name = "Catalog")
public class CatalogController {

    private final CatalogService catalog;

    public CatalogController(CatalogService catalog) {
        this.catalog = catalog;
    }

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "List all marketplace catalog products")
    public List<CatalogProduct> list() {
        return catalog.listAll();
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @SecurityRequirement(name = "bearer")
    @Operation(summary = "Add a catalog product (MANAGER only)")
    public ResponseEntity<CatalogProduct> create(@Valid @RequestBody CatalogProductRequest req) {
        CatalogProduct created = catalog.create(
                req.sku(),
                req.name(),
                req.category(),
                req.price(),
                req.description(),
                req.imageUrl(),
                req.inStock() == null || req.inStock()
        );
        return ResponseEntity.status(201).body(created);
    }

    @PutMapping(path = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @SecurityRequirement(name = "bearer")
    @Operation(summary = "Update an existing catalog product (MANAGER only)")
    public CatalogProduct update(@PathVariable UUID id, @Valid @RequestBody CatalogProductRequest req) {
        return catalog.update(
                id,
                req.sku(),
                req.name(),
                req.category(),
                req.price(),
                req.description(),
                req.imageUrl(),
                req.inStock() == null || req.inStock()
        );
    }
}

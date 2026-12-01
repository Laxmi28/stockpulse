package com.stockpulse.product.controller;

import com.stockpulse.inventory.dto.SnapshotResponse;
import com.stockpulse.product.dto.OrderRequest;
import com.stockpulse.product.dto.ProductResponse;
import com.stockpulse.product.service.ProductService;
import com.stockpulse.suggestion.service.SuggestionGenerationService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Exposes product, order, inventory-history, and manual-suggestion endpoints. */
@RestController
@RequestMapping("/products")
@CrossOrigin(origins = "${frontend.origin:http://localhost:5173}")
public class ProductController {
    private final ProductService productService;
    private final SuggestionGenerationService suggestionGenerationService;

    /** Creates the controller with product and suggestion services. */
    public ProductController(ProductService productService, SuggestionGenerationService suggestionGenerationService) {
        this.productService = productService;
        this.suggestionGenerationService = suggestionGenerationService;
    }

    /** Lists all seeded products. */
    @GetMapping
    public List<ProductResponse> list() { return productService.findAll(); }

    /** Returns one product by identifier. */
    @GetMapping("/{id}")
    public ProductResponse get(@PathVariable String id) { return productService.findById(id); }

    /** Returns the product's inventory snapshots, newest first. */
    @GetMapping("/{id}/snapshots")
    public List<SnapshotResponse> snapshots(@PathVariable String id) {
        return productService.snapshotsFor(id).stream().map(SnapshotResponse::from).toList();
    }

    /** Applies a validated order and returns the updated product. */
    @PostMapping("/{id}/orders")
    public ResponseEntity<ProductResponse> order(@PathVariable String id, @Valid @RequestBody OrderRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(productService.order(id, request.quantity()));
    }

    /** Requests a manual pricing and replenishment recommendation for a product. */
    @PostMapping("/{id}/suggestions")
    public ResponseEntity<Void> suggestions(@PathVariable String id) {
        suggestionGenerationService.generateForProduct(id);
        return ResponseEntity.status(HttpStatus.ACCEPTED).build();
    }
}
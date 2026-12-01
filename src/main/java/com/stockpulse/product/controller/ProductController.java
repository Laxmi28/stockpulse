package com.stockpulse.product.controller;

import com.stockpulse.inventory.dto.SnapshotResponse;
import com.stockpulse.product.dto.OrderRequest;
import com.stockpulse.product.dto.ProductResponse;
import com.stockpulse.product.service.ProductService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.http.HttpStatus;

@RestController
@RequestMapping("/products")
@CrossOrigin(origins = "${frontend.origin:http://localhost:5173}")
public class ProductController {
    private final ProductService productService;

    public ProductController(ProductService productService) { this.productService = productService; }

    @GetMapping
    public List<ProductResponse> list() { return productService.findAll(); }

    @GetMapping("/{id}")
    public ProductResponse get(@PathVariable String id) { return productService.findById(id); }

    @GetMapping("/{id}/snapshots")
    public List<SnapshotResponse> snapshots(@PathVariable String id) {
        return productService.snapshotsFor(id).stream().map(SnapshotResponse::from).toList();
    }

    @PostMapping("/{id}/orders")
    public ResponseEntity<ProductResponse> order(@PathVariable String id, @Valid @RequestBody OrderRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(productService.order(id, request.quantity()));
    }
}
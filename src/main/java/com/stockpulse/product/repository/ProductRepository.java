package com.stockpulse.product.repository;

import com.stockpulse.product.model.Product;
import org.springframework.data.jpa.repository.JpaRepository;

/** Persistence operations for catalog products keyed by their business identifier. */
public interface ProductRepository extends JpaRepository<Product, String> {
}
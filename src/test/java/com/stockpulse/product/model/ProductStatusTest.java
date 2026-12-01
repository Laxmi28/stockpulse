package com.stockpulse.product.model;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class ProductStatusTest {
    @Test
    void allowsReviewRoundTrip() {
        Product product = new Product("id", "sku", "name", "cat", BigDecimal.ONE, 5, 2, 1);
        assertDoesNotThrow(() -> product.transitionTo(ProductStatus.PRICE_REVIEW_PENDING));
        assertDoesNotThrow(() -> product.transitionTo(ProductStatus.ACTIVE));
    }

    @Test
    void rejectsIllegalTransitionFromOutOfStock() {
        Product product = new Product("id", "sku", "name", "cat", BigDecimal.ONE, 0, 2, 1);
        assertThrows(IllegalStateException.class, () -> product.transitionTo(ProductStatus.ACTIVE));
    }
}
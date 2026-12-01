package com.stockpulse.product.dto;

import jakarta.validation.constraints.Min;

/** Request body for placing an order against a product's available stock. */
public record OrderRequest(@Min(value = 1, message = "quantity must be at least 1") int quantity) {
}
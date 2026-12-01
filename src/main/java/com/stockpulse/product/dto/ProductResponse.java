package com.stockpulse.product.dto;

import com.stockpulse.product.model.Product;
import com.stockpulse.product.model.ProductStatus;
import java.math.BigDecimal;

public record ProductResponse(String id, String sku, String name, String category,
                              BigDecimal currentPrice, int stockLevel, int reorderThreshold,
                              int demandVelocity, ProductStatus status) {
    public static ProductResponse from(Product product) {
        return new ProductResponse(product.getId(), product.getSku(), product.getName(), product.getCategory(),
                product.getCurrentPrice(), product.getStockLevel(), product.getReorderThreshold(),
                product.getDemandVelocity(), product.getStatus());
    }
}
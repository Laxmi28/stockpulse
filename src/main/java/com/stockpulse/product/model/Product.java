package com.stockpulse.product.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Version;
import java.math.BigDecimal;

@Entity
public class Product {
    @Id
    private String id;
    private String sku;
    private String name;
    private String category;
    private BigDecimal currentPrice;
    private int stockLevel;
    private int reorderThreshold;
    private int demandVelocity;
    @Enumerated(EnumType.STRING)
    private ProductStatus status;
    @Version
    private long version;

    protected Product() {
    }

    public Product(String id, String sku, String name, String category, BigDecimal currentPrice,
                   int stockLevel, int reorderThreshold, int demandVelocity) {
        this.id = id;
        this.sku = sku;
        this.name = name;
        this.category = category;
        this.currentPrice = currentPrice;
        this.stockLevel = stockLevel;
        this.reorderThreshold = reorderThreshold;
        this.demandVelocity = demandVelocity;
        this.status = stockLevel == 0 ? ProductStatus.OUT_OF_STOCK : ProductStatus.ACTIVE;
    }

    public void applyOrder(int quantity) {
        if (quantity <= 0 || quantity > stockLevel) {
            throw new IllegalArgumentException("Order quantity must be positive and no greater than stock");
        }
        stockLevel -= quantity;
        demandVelocity += quantity;
        if (stockLevel == 0) {
            status = ProductStatus.OUT_OF_STOCK;
        }
    }

    public void transitionTo(ProductStatus next) {
        if (status == next) {
            return;
        }
        boolean allowed = status == ProductStatus.ACTIVE && next == ProductStatus.PRICE_REVIEW_PENDING
                || status == ProductStatus.PRICE_REVIEW_PENDING && next == ProductStatus.ACTIVE
                || next == ProductStatus.OUT_OF_STOCK;
        if (!allowed) {
            throw new IllegalStateException("Illegal product status transition: " + status + " -> " + next);
        }
        status = next;
    }

    /** Applies an approved price change while leaving inventory unchanged. */
    public void applyPrice(BigDecimal price) {
        if (price == null || price.signum() <= 0) {
            throw new IllegalArgumentException("Price must be positive");
        }
        currentPrice = price;
    }

    public String getId() { return id; }
    public String getSku() { return sku; }
    public String getName() { return name; }
    public String getCategory() { return category; }
    public BigDecimal getCurrentPrice() { return currentPrice; }
    public int getStockLevel() { return stockLevel; }
    public int getReorderThreshold() { return reorderThreshold; }
    public int getDemandVelocity() { return demandVelocity; }
    public ProductStatus getStatus() { return status; }
    public long getVersion() { return version; }
}
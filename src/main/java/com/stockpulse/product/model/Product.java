package com.stockpulse.product.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Version;
import java.math.BigDecimal;

/** Catalog product whose price and inventory are managed by StockPulse. */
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

    /** Constructor required by JPA. */
    protected Product() {
    }

    /** Creates an active product, or an out-of-stock product when stock is zero. */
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

    /** Applies an order and increases demand velocity. */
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

    /** Receives an approved replenishment quantity into available inventory. */
    public void receiveReorder(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Reorder quantity must be positive");
        }
        stockLevel += quantity;
        if (status == ProductStatus.OUT_OF_STOCK) {
            status = ProductStatus.ACTIVE;
        }
    }

    /** Transitions the product through the allowed approval lifecycle states. */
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

    /** Returns the product identifier. */
    public String getId() { return id; }
    /** Returns the stock-keeping unit. */
    public String getSku() { return sku; }
    /** Returns the display name. */
    public String getName() { return name; }
    /** Returns the catalog category. */
    public String getCategory() { return category; }
    /** Returns the currently captured price. */
    public BigDecimal getCurrentPrice() { return currentPrice; }
    /** Returns available stock. */
    public int getStockLevel() { return stockLevel; }
    /** Returns the low-stock threshold. */
    public int getReorderThreshold() { return reorderThreshold; }
    /** Returns accumulated demand velocity. */
    public int getDemandVelocity() { return demandVelocity; }
    /** Returns the current product workflow status. */
    public ProductStatus getStatus() { return status; }
    /** Returns the JPA optimistic-lock version. */
    public long getVersion() { return version; }
}
package com.stockpulse.inventory.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
public class InventorySnapshot {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String productId;
    private int stockLevel;
    private int demandVelocity;
    private BigDecimal price;
    @Enumerated(EnumType.STRING)
    private SnapshotCause cause;
    private Instant capturedAt;

    protected InventorySnapshot() {
    }

    public InventorySnapshot(String productId, int stockLevel, int demandVelocity,
                             BigDecimal price, SnapshotCause cause) {
        this.productId = productId;
        this.stockLevel = stockLevel;
        this.demandVelocity = demandVelocity;
        this.price = price;
        this.cause = cause;
        this.capturedAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getProductId() { return productId; }
    public int getStockLevel() { return stockLevel; }
    public int getDemandVelocity() { return demandVelocity; }
    public BigDecimal getPrice() { return price; }
    public SnapshotCause getCause() { return cause; }
    public Instant getCapturedAt() { return capturedAt; }
}
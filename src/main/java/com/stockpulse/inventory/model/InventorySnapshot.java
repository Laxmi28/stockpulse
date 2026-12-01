package com.stockpulse.inventory.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.math.BigDecimal;
import java.time.Instant;

/** Immutable point-in-time inventory and price observation. */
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

    /** Constructor required by JPA. */
    protected InventorySnapshot() {
    }

    /** Captures inventory state with the supplied business cause. */
    public InventorySnapshot(String productId, int stockLevel, int demandVelocity,
                             BigDecimal price, SnapshotCause cause) {
        this.productId = productId;
        this.stockLevel = stockLevel;
        this.demandVelocity = demandVelocity;
        this.price = price;
        this.cause = cause;
        this.capturedAt = Instant.now();
    }

    /** Returns the generated snapshot identifier. */
    public Long getId() { return id; }
    /** Returns the associated product identifier. */
    public String getProductId() { return productId; }
    /** Returns stock at capture time. */
    public int getStockLevel() { return stockLevel; }
    /** Returns demand velocity at capture time. */
    public int getDemandVelocity() { return demandVelocity; }
    /** Returns price at capture time. */
    public BigDecimal getPrice() { return price; }
    /** Returns why the snapshot was captured. */
    public SnapshotCause getCause() { return cause; }
    /** Returns the capture timestamp. */
    public Instant getCapturedAt() { return capturedAt; }
}
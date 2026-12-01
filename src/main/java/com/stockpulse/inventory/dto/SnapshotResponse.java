package com.stockpulse.inventory.dto;

import com.stockpulse.inventory.model.InventorySnapshot;
import com.stockpulse.inventory.model.SnapshotCause;
import java.math.BigDecimal;
import java.time.Instant;

public record SnapshotResponse(Long id, String productId, int stockLevel, int demandVelocity,
                               BigDecimal price, SnapshotCause cause, Instant capturedAt) {
    public static SnapshotResponse from(InventorySnapshot snapshot) {
        return new SnapshotResponse(snapshot.getId(), snapshot.getProductId(), snapshot.getStockLevel(),
                snapshot.getDemandVelocity(), snapshot.getPrice(), snapshot.getCause(), snapshot.getCapturedAt());
    }
}
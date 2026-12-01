package com.stockpulse.inventory.event;

import java.math.BigDecimal;

public record InventoryChangedEvent(String productId, String productName, String category,
                                    BigDecimal currentPrice, int stockLevel, int reorderThreshold,
                                    int demandVelocity) {
}
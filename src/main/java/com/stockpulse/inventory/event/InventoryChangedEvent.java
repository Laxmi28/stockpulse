package com.stockpulse.inventory.event;

import java.math.BigDecimal;

/** Immutable event published after an order changes a product's inventory state. */
public record InventoryChangedEvent(String productId, String productName, String category,
                                    BigDecimal currentPrice, int stockLevel, int reorderThreshold,
                                    int demandVelocity) {
}
package com.stockpulse.engine.model;

import java.math.BigDecimal;

/** Combined pricing and replenishment recommendation produced by a strategy. */
public record Recommendation(BigDecimal recommendedPrice, BigDecimal priceConfidence,
                             int reorderQuantity, BigDecimal reorderConfidence, String reasoning) {
}
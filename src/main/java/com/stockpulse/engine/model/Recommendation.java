package com.stockpulse.engine.model;

import java.math.BigDecimal;

public record Recommendation(BigDecimal recommendedPrice, BigDecimal priceConfidence,
                             int reorderQuantity, BigDecimal reorderConfidence, String reasoning) {
}
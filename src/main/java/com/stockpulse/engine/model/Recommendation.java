package com.stockpulse.engine.model;

import com.stockpulse.suggestion.model.StrategyUsed;
import java.math.BigDecimal;

/** Combined pricing and replenishment recommendation produced by a strategy. */
public record Recommendation(BigDecimal recommendedPrice, BigDecimal priceConfidence,
                             int reorderQuantity, BigDecimal reorderConfidence, String reasoning,
                              StrategyUsed strategyUsed, boolean fallbackUsed, String fallbackReason) {
    /** Creates a rule-based recommendation without fallback metadata. */
    public Recommendation(BigDecimal recommendedPrice, BigDecimal priceConfidence, int reorderQuantity,
                          BigDecimal reorderConfidence, String reasoning) {
        this(recommendedPrice, priceConfidence, reorderQuantity, reorderConfidence, reasoning,
                StrategyUsed.RULE_BASED, false, null);
    }

    /** Creates a recommendation with strategy metadata and no fallback reason. */
    public Recommendation(BigDecimal recommendedPrice, BigDecimal priceConfidence, int reorderQuantity,
                          BigDecimal reorderConfidence, String reasoning, StrategyUsed strategyUsed,
                          boolean fallbackUsed) {
        this(recommendedPrice, priceConfidence, reorderQuantity, reorderConfidence, reasoning,
                strategyUsed, fallbackUsed, null);
    }
}
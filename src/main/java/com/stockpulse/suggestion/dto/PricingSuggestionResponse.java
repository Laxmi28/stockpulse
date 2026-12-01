package com.stockpulse.suggestion.dto;

import com.stockpulse.engine.model.TriggerType;
import com.stockpulse.suggestion.model.PricingSuggestion;
import com.stockpulse.suggestion.model.StrategyUsed;
import com.stockpulse.suggestion.model.SuggestionOrigin;
import com.stockpulse.suggestion.model.SuggestionStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Public API representation of a pricing suggestion. */
public record PricingSuggestionResponse(UUID id, String productId, TriggerType triggerType,
        SuggestionOrigin origin, BigDecimal currentPrice, BigDecimal recommendedPrice,
        BigDecimal confidence, String reasoning, StrategyUsed strategyUsed, boolean fallbackUsed,
        String fallbackReason,
        SuggestionStatus status, Instant createdAt) {
    /** Converts the persistence entity into an API response. */
    public static PricingSuggestionResponse from(PricingSuggestion s) {
        return new PricingSuggestionResponse(s.getId(), s.getProductId(), s.getTriggerType(), s.getOrigin(),
                s.getCurrentPrice(), s.getRecommendedPrice(), s.getConfidence(), s.getReasoning(),
                s.getStrategyUsed(), s.isFallbackUsed(), s.getFallbackReason(), s.getStatus(), s.getCreatedAt());
    }
}
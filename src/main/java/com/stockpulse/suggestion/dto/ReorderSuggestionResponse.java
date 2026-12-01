package com.stockpulse.suggestion.dto;

import com.stockpulse.engine.model.TriggerType;
import com.stockpulse.suggestion.model.ReorderSuggestion;
import com.stockpulse.suggestion.model.StrategyUsed;
import com.stockpulse.suggestion.model.SuggestionOrigin;
import com.stockpulse.suggestion.model.SuggestionStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Public API representation of a reorder suggestion. */
public record ReorderSuggestionResponse(UUID id, String productId, TriggerType triggerType,
        SuggestionOrigin origin, int currentStock, int recommendedQty, BigDecimal confidence,
        String reasoning, StrategyUsed strategyUsed, boolean fallbackUsed, SuggestionStatus status,
        String fallbackReason,
        Instant createdAt) {
    /** Converts the persistence entity into an API response. */
    public static ReorderSuggestionResponse from(ReorderSuggestion s) {
        return new ReorderSuggestionResponse(s.getId(), s.getProductId(), s.getTriggerType(), s.getOrigin(),
                s.getCurrentStock(), s.getRecommendedQty(), s.getConfidence(), s.getReasoning(),
                s.getStrategyUsed(), s.isFallbackUsed(), s.getStatus(), s.getFallbackReason(), s.getCreatedAt());
    }
}
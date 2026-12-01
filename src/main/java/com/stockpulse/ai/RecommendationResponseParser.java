package com.stockpulse.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.stockpulse.engine.model.Recommendation;
import java.math.BigDecimal;
import org.springframework.stereotype.Component;

/** Parses and validates the strict JSON contract returned by the language model. */
@Component
public class RecommendationResponseParser {
    private final ObjectMapper objectMapper;

    /** Creates a parser backed by Jackson. */
    public RecommendationResponseParser(ObjectMapper objectMapper) { this.objectMapper = objectMapper; }

    /**
     * Parses a model response after removing optional Markdown fences.
     *
     * @param rawResponse raw model content
     * @param currentPrice current product price
     * @param reorderThreshold maximum quantity multiplier reference
     * @return validated recommendation
     */
    public Recommendation parse(String rawResponse, BigDecimal currentPrice, int reorderThreshold) {
        try {
            String json = rawResponse.trim().replaceFirst("^```(?:json)?\\s*", "")
                    .replaceFirst("\\s*```$", "").trim();
            JsonNode node = objectMapper.readTree(json);
            BigDecimal price = requiredDecimal(node, "recommendedPrice");
            BigDecimal priceConfidence = requiredDecimal(node, "priceConfidence");
            int quantity = requiredInt(node, "reorderQuantity");
            BigDecimal reorderConfidence = requiredDecimal(node, "reorderConfidence");
            String reasoning = node.path("reasoning").asText("").trim();
            BigDecimal lower = currentPrice.multiply(BigDecimal.valueOf(0.70));
            BigDecimal upper = currentPrice.multiply(BigDecimal.valueOf(1.30));
            if (price.signum() <= 0 || price.compareTo(lower) < 0 || price.compareTo(upper) > 0
                    || quantity < 0 || quantity > reorderThreshold * 10
                    || outsideConfidence(priceConfidence) || outsideConfidence(reorderConfidence)
                    || reasoning.isEmpty() || reasoning.split("\\s+").length > 80) {
                throw new IllegalArgumentException("LLM recommendation failed validation");
            }
            return new Recommendation(price, priceConfidence, quantity, reorderConfidence, reasoning,
                    com.stockpulse.suggestion.model.StrategyUsed.AI, false);
        } catch (Exception ex) {
            throw new IllegalArgumentException("Invalid LLM recommendation JSON", ex);
        }
    }

    private BigDecimal requiredDecimal(JsonNode node, String field) {
        if (!node.has(field) || !node.get(field).isNumber()) throw new IllegalArgumentException("Missing " + field);
        return node.get(field).decimalValue();
    }

    private int requiredInt(JsonNode node, String field) {
        if (!node.has(field) || !node.get(field).canConvertToInt()) throw new IllegalArgumentException("Missing " + field);
        return node.get(field).intValue();
    }

    private boolean outsideConfidence(BigDecimal value) {
        return value.compareTo(BigDecimal.ZERO) < 0 || value.compareTo(BigDecimal.ONE) > 0;
    }
}
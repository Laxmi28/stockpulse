package com.stockpulse.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

/** Tests validation of the strict AI recommendation response contract. */
class RecommendationResponseParserTest {
    private final RecommendationResponseParser parser = new RecommendationResponseParser(new ObjectMapper());

    @Test
    void acceptsFencedJson() {
        var result = parser.parse("```json {\"recommendedPrice\": 65.99, \"priceConfidence\": 0.7,"
                + " \"reorderQuantity\": 20, \"reorderConfidence\": 0.8, \"reasoning\": \"Demand is rising.\"}```",
                new BigDecimal("59.99"), 12);
        assertEquals(new BigDecimal("65.99"), result.recommendedPrice());
    }

    @Test
    void rejectsPriceOutsideThirtyPercent() {
        assertThrows(IllegalArgumentException.class, () -> parser.parse(
                "{\"recommendedPrice\": 100, \"priceConfidence\": 0.7, \"reorderQuantity\": 5,"
                        + " \"reorderConfidence\": 0.8, \"reasoning\": \"Too expensive.\"}",
                new BigDecimal("59.99"), 12));
    }
}
package com.stockpulse.engine.service;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import com.stockpulse.ai.LLMGateway;
import com.stockpulse.ai.RecommendationResponseParser;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.stockpulse.engine.model.TriggerDecision;
import com.stockpulse.engine.model.TriggerType;
import com.stockpulse.product.model.Product;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Tests AI strategy success and transparent rule-based fallback behavior. */
@ExtendWith(MockitoExtension.class)
class AiStrategyTest {
    @Mock LLMGateway gateway;

    @Test
    void fallsBackWhenGatewayFails() {
        when(gateway.complete(org.mockito.ArgumentMatchers.anyString())).thenThrow(new IllegalStateException("offline"));
        Product product = new Product("id", "sku", "item", "cat", new BigDecimal("20.00"), 5, 10, 3);
        var result = new AiStrategy(gateway, new RecommendationResponseParser(new ObjectMapper()), new RuleBasedStrategy())
                .recommend(product, new TriggerDecision(TriggerType.LOW_STOCK, true, false));
        assertTrue(result.fallbackUsed());
        assertTrue(result.reasoning().startsWith("AI unavailable;"));
        assertTrue(result.fallbackReason().contains("offline"));
    }
}
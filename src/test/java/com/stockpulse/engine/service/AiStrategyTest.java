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
import java.util.concurrent.Executor;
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

    @Test
    void executesGatewayOnProvidedExecutor() {
        when(gateway.complete(org.mockito.ArgumentMatchers.anyString())).thenAnswer(invocation ->
                "{\"recommendedPrice\":20,\"priceConfidence\":0.5,\"reorderQuantity\":5,"
                        + "\"reorderConfidence\":0.5,\"reasoning\":\"Provider response.\"}");
        Product product = new Product("id", "sku", "item", "cat", new BigDecimal("20.00"), 5, 10, 3);
        Executor executor = Runnable::run;
        var result = new AiStrategy(gateway, new RecommendationResponseParser(new ObjectMapper()),
                new RuleBasedStrategy(), executor, 1, 5)
                .recommend(product, new TriggerDecision(TriggerType.LOW_STOCK, true, false));
        assertTrue(!result.fallbackUsed());
    }
}
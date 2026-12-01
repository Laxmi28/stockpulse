package com.stockpulse.engine.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.stockpulse.engine.model.TriggerDecision;
import com.stockpulse.engine.model.TriggerType;
import com.stockpulse.product.model.Product;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class RuleBasedStrategyTest {
    private final RuleBasedStrategy strategy = new RuleBasedStrategy();

    @Test
    void raisesPriceForDemandSpikeAndRoundsToNinetyNine() {
        Product product = new Product("id", "sku", "hoodie", "apparel", new BigDecimal("59.99"), 10, 12, 20);
        var recommendation = strategy.recommend(product, new TriggerDecision(TriggerType.DEMAND_SPIKE, true, true));
        assertEquals(new BigDecimal("65.99"), recommendation.recommendedPrice());
        assertEquals(0, new BigDecimal("0.7").compareTo(recommendation.priceConfidence()));
        assertEquals(60, recommendation.reorderQuantity());
    }

    @Test
    void holdsPriceForLowVelocityLowStock() {
        Product product = new Product("id", "sku", "shirt", "apparel", new BigDecimal("24.99"), 8, 15, 3);
        var recommendation = strategy.recommend(product, new TriggerDecision(TriggerType.LOW_STOCK, true, false));
        assertEquals(new BigDecimal("24.99"), recommendation.recommendedPrice());
        assertEquals(0, new BigDecimal("0.4").compareTo(recommendation.priceConfidence()));
        assertEquals(25, recommendation.reorderQuantity());
    }
}
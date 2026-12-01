package com.stockpulse.engine.service;

import com.stockpulse.engine.model.Recommendation;
import com.stockpulse.engine.model.TriggerDecision;
import com.stockpulse.engine.model.TriggerType;
import com.stockpulse.product.model.Product;
import com.stockpulse.suggestion.model.StrategyUsed;
import java.math.BigDecimal;
import java.math.RoundingMode;
import org.springframework.stereotype.Component;

/** Generates deterministic recommendations without an external AI provider. */
@Component
public class RuleBasedStrategy implements RecommendationStrategy {
    /** Applies the configured baseline pricing and reorder rules. */
    @Override
    public Recommendation recommend(Product product, TriggerDecision trigger) {
        if (trigger.triggerType() == TriggerType.MANUAL) {
            return new Recommendation(product.getCurrentPrice().setScale(2), BigDecimal.valueOf(0.3),
                    reorderQuantity(product), BigDecimal.valueOf(0.3),
                    "Manual review requested: preserve the current price and review replenishment against current stock.");
        }
        BigDecimal price = recommendedPrice(product, trigger);
        BigDecimal confidence = priceConfidence(product, trigger);
        int reorderQuantity = reorderQuantity(product);
        String reasoning = "Rule-based recommendation for " + trigger.triggerType().name().toLowerCase().replace('_', ' ')
                + ": protect stock based on current inventory and demand velocity.";
        return new Recommendation(price, confidence, reorderQuantity, confidence, reasoning,
                StrategyUsed.RULE_BASED, false);
    }

    private BigDecimal recommendedPrice(Product product, TriggerDecision trigger) {
        if (trigger.triggerType() == TriggerType.DEMAND_SPIKE) {
            BigDecimal wholePart = product.getCurrentPrice().multiply(BigDecimal.valueOf(1.10))
                    .setScale(0, RoundingMode.DOWN);
            return wholePart.add(BigDecimal.valueOf(0.99)).setScale(2);
        }
        if (product.getDemandVelocity() >= 5) {
            return product.getCurrentPrice().multiply(BigDecimal.valueOf(1.05)).setScale(2, RoundingMode.HALF_UP);
        }
        return product.getCurrentPrice().setScale(2);
    }

    private BigDecimal priceConfidence(Product product, TriggerDecision trigger) {
        if (trigger.triggerType() == TriggerType.DEMAND_SPIKE) return BigDecimal.valueOf(0.7);
        return product.getDemandVelocity() >= 5 ? BigDecimal.valueOf(0.6) : BigDecimal.valueOf(0.4);
    }

    private int reorderQuantity(Product product) {
        int demandBased = product.getDemandVelocity() * 3;
        int thresholdBased = 2 * product.getReorderThreshold() - product.getStockLevel();
        int requested = Math.max(thresholdBased, demandBased);
        return Math.max(0, ((requested + 4) / 5) * 5);
    }
}
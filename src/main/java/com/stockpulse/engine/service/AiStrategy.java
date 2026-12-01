package com.stockpulse.engine.service;

import com.stockpulse.ai.LLMGateway;
import com.stockpulse.ai.RecommendationResponseParser;
import com.stockpulse.engine.model.Recommendation;
import com.stockpulse.engine.model.TriggerDecision;
import com.stockpulse.product.model.Product;
import com.stockpulse.suggestion.model.StrategyUsed;
import java.math.BigDecimal;
import org.springframework.stereotype.Component;

/** Uses the configured LLM and falls back to deterministic rules on any AI failure. */
@Component
public class AiStrategy implements RecommendationStrategy {
    private final LLMGateway gateway;
    private final RecommendationResponseParser parser;
    private final RuleBasedStrategy fallback;

    /** Creates the AI strategy with its gateway, validator, and fallback strategy. */
    public AiStrategy(LLMGateway gateway, RecommendationResponseParser parser, RuleBasedStrategy fallback) {
        this.gateway = gateway;
        this.parser = parser;
        this.fallback = fallback;
    }

    /**
     * Requests one combined pricing/reorder recommendation and marks fallback results transparently.
     */
    @Override
    public Recommendation recommend(Product product, TriggerDecision trigger) {
        try {
            Recommendation parsed = parser.parse(gateway.complete(prompt(product, trigger)),
                    product.getCurrentPrice(), product.getReorderThreshold());
            return parsed;
        } catch (RuntimeException failure) {
            Recommendation rule = fallback.recommend(product, trigger);
            return new Recommendation(rule.recommendedPrice(), rule.priceConfidence(), rule.reorderQuantity(),
                    rule.reorderConfidence(), "AI unavailable; " + rule.reasoning(), StrategyUsed.RULE_BASED, true,
                    failure.getMessage() == null ? failure.getClass().getSimpleName() : failure.getMessage());
        }
    }

    private String prompt(Product product, TriggerDecision trigger) {
        String triggerInstruction = switch (trigger.triggerType()) {
            case LOW_STOCK -> "Prioritize replenishment and protect availability; change price only modestly. ";
            case DEMAND_SPIKE -> "Prioritize preventing a stockout during the demand spike; recommend enough stock for the next selling period. ";
            case MANUAL -> "Explain the recommendation using the current inventory facts without assuming an automatic trigger. ";
        };
        return "Return JSON only with fields recommendedPrice, priceConfidence, reorderQuantity, "
                + "reorderConfidence, reasoning. Reasoning must be plain English and <=80 words. "
                + "Price must stay within +/-30% of current price; quantity must be 0..10x threshold. "
                + triggerInstruction + "Raise price to protect stock, discount only to clear slow movers. "
                + "Product=" + product.getName() + ", category=" + product.getCategory()
                + ", currentPrice=" + product.getCurrentPrice() + ", stock=" + product.getStockLevel()
                + ", threshold=" + product.getReorderThreshold() + ", velocity=" + product.getDemandVelocity()
                + ", trigger=" + trigger.triggerType() + ", lowStock=" + trigger.lowStock()
                + ", demandSpike=" + trigger.demandSpike() + ".";
    }
}
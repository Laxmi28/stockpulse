package com.stockpulse.engine.service;

import com.stockpulse.engine.model.Recommendation;
import com.stockpulse.engine.model.TriggerDecision;
import com.stockpulse.product.model.Product;

/** Contract for generating pricing and reorder recommendations. */
public interface RecommendationStrategy {
    /**
     * Generates a recommendation for the supplied product and trigger.
     *
     * @param product product state that caused the trigger
     * @param trigger evaluated trigger context
     * @return pricing and reorder recommendation
     */
    Recommendation recommend(Product product, TriggerDecision trigger);
}
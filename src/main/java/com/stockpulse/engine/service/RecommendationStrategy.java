package com.stockpulse.engine.service;

import com.stockpulse.engine.model.Recommendation;
import com.stockpulse.engine.model.TriggerDecision;
import com.stockpulse.product.model.Product;

public interface RecommendationStrategy {
    Recommendation recommend(Product product, TriggerDecision trigger);
}
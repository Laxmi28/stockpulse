package com.stockpulse.engine.service;

import com.stockpulse.engine.model.TriggerDecision;
import com.stockpulse.engine.model.TriggerType;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Evaluates whether a product has crossed a configured inventory trigger. */
@Component
public class TriggerEvaluator {
    private final int velocitySpikeThreshold;

    /** Creates an evaluator using the configured demand-velocity threshold. */
    public TriggerEvaluator(@Value("${commerce.trigger.velocity-spike:20}") int velocitySpikeThreshold) {
        this.velocitySpikeThreshold = velocitySpikeThreshold;
    }

    /**
     * Evaluates low-stock and demand-spike conditions.
     *
     * @return a decision when at least one condition is true, otherwise empty
     */
    public Optional<TriggerDecision> evaluate(int stock, int reorderThreshold, int velocity) {
        boolean lowStock = stock < reorderThreshold;
        boolean demandSpike = velocity >= velocitySpikeThreshold;
        if (!lowStock && !demandSpike) {
            return Optional.empty();
        }
        TriggerType type = demandSpike ? TriggerType.DEMAND_SPIKE : TriggerType.LOW_STOCK;
        return Optional.of(new TriggerDecision(type, lowStock, demandSpike));
    }
}
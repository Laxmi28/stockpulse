package com.stockpulse.engine.service;

import com.stockpulse.engine.model.StrategyMode;
import java.util.concurrent.atomic.AtomicReference;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Thread-safe in-memory holder for the currently active recommendation strategy. */
@Component
public class StrategyHolder {
    private final AtomicReference<StrategyMode> mode;
    private final RecommendationStrategy ruleBased;
    private final RecommendationStrategy ai;

    /** Initializes the active mode from configuration. */
    public StrategyHolder(@Value("${commerce.strategy.default:RULE_BASED}") StrategyMode defaultMode,
                          RuleBasedStrategy ruleBased, AiStrategy ai) {
        this.mode = new AtomicReference<>(defaultMode);
        this.ruleBased = ruleBased;
        this.ai = ai;
    }

    /** Returns the currently selected strategy mode. */
    public StrategyMode mode() { return mode.get(); }

    /** Changes the active mode without restarting the application. */
    public void setMode(StrategyMode next) { mode.set(next); }

    /** Delegates recommendation generation to the currently selected strategy. */
    public com.stockpulse.engine.model.Recommendation recommend(
            com.stockpulse.product.model.Product product,
            com.stockpulse.engine.model.TriggerDecision trigger) {
        return (mode.get() == StrategyMode.AI ? ai : ruleBased).recommend(product, trigger);
    }
}
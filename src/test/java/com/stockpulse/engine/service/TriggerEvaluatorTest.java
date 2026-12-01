package com.stockpulse.engine.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.stockpulse.engine.model.TriggerType;
import org.junit.jupiter.api.Test;

class TriggerEvaluatorTest {
    private final TriggerEvaluator evaluator = new TriggerEvaluator(20);

    @Test
    void detectsLowStock() {
        var decision = evaluator.evaluate(8, 15, 3);
        assertTrue(decision.isPresent());
        assertEquals(TriggerType.LOW_STOCK, decision.get().triggerType());
        assertTrue(decision.get().lowStock());
        assertTrue(!decision.get().demandSpike());
    }

    @Test
    void detectsSpikeAndGivesSpikePriorityWhenBothFire() {
        var decision = evaluator.evaluate(8, 15, 20);
        assertTrue(decision.isPresent());
        assertEquals(TriggerType.DEMAND_SPIKE, decision.get().triggerType());
        assertTrue(decision.get().lowStock());
        assertTrue(decision.get().demandSpike());
    }

    @Test
    void ignoresNormalInventory() {
        assertTrue(evaluator.evaluate(20, 15, 19).isEmpty());
    }
}
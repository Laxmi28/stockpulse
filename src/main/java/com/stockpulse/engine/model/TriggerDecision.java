package com.stockpulse.engine.model;

/** Result of evaluating the current product inventory against configured triggers. */
public record TriggerDecision(TriggerType triggerType, boolean lowStock, boolean demandSpike) {
}
package com.stockpulse.engine.model;

public record TriggerDecision(TriggerType triggerType, boolean lowStock, boolean demandSpike) {
}
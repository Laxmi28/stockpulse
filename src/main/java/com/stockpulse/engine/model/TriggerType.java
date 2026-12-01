package com.stockpulse.engine.model;

/** Identifies the inventory condition that initiated a recommendation. */
public enum TriggerType {
    LOW_STOCK,
    DEMAND_SPIKE,
    MANUAL
}
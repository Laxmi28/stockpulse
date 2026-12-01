package com.stockpulse.inventory.model;

/** Business event that produced an inventory snapshot. */
public enum SnapshotCause {
    SEED,
    ORDER,
    PRICE_CHANGE,
    REORDER_APPROVAL,
    DECAY
}
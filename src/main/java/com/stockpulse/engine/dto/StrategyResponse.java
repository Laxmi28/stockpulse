package com.stockpulse.engine.dto;

import com.stockpulse.engine.model.StrategyMode;

/** API response containing the active recommendation strategy. */
public record StrategyResponse(StrategyMode mode) {
}
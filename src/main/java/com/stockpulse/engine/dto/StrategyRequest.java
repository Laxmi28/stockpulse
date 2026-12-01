package com.stockpulse.engine.dto;

import com.stockpulse.engine.model.StrategyMode;

/** Request body used to change the active recommendation strategy. */
public record StrategyRequest(StrategyMode mode) {
}
package com.stockpulse.engine.controller;

import com.stockpulse.engine.dto.StrategyRequest;
import com.stockpulse.engine.dto.StrategyResponse;
import com.stockpulse.engine.service.StrategyHolder;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Exposes runtime strategy inspection and switching endpoints. */
@RestController
@RequestMapping("/settings/strategy")
public class StrategyController {
    private final StrategyHolder holder;

    /** Creates the strategy settings controller. */
    public StrategyController(StrategyHolder holder) { this.holder = holder; }

    /** Returns the active strategy mode. */
    @GetMapping
    public StrategyResponse get() { return new StrategyResponse(holder.mode()); }

    /** Updates the active strategy mode without restarting the service. */
    @PutMapping
    public ResponseEntity<StrategyResponse> put(@RequestBody StrategyRequest request) {
        holder.setMode(request.mode());
        return ResponseEntity.ok(new StrategyResponse(holder.mode()));
    }
}
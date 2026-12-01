package com.stockpulse.suggestion.controller;

import com.stockpulse.suggestion.dto.PricingSuggestionResponse;
import com.stockpulse.suggestion.dto.ReorderSuggestionResponse;
import com.stockpulse.suggestion.model.SuggestionStatus;
import com.stockpulse.suggestion.service.SuggestionQueryService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Exposes read-only suggestion listing endpoints. */
@RestController
@RequestMapping("/suggestions")
public class SuggestionController {
    private final SuggestionQueryService service;

    /** Creates the controller with the suggestion query service. */
    public SuggestionController(SuggestionQueryService service) { this.service = service; }

    /** Returns pricing suggestions filtered by status. */
    @GetMapping("/pricing")
    public List<PricingSuggestionResponse> pricing(
            @RequestParam(defaultValue = "PENDING") SuggestionStatus status) {
        return service.pricing(status);
    }

    /** Returns reorder suggestions filtered by status. */
    @GetMapping("/reorder")
    public List<ReorderSuggestionResponse> reorder(
            @RequestParam(defaultValue = "PENDING") SuggestionStatus status) {
        return service.reorder(status);
    }
}
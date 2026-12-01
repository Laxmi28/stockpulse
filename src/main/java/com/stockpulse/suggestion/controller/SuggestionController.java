package com.stockpulse.suggestion.controller;

import com.stockpulse.suggestion.dto.PricingSuggestionResponse;
import com.stockpulse.suggestion.dto.ReorderSuggestionResponse;
import com.stockpulse.suggestion.service.SuggestionDecisionService;
import com.stockpulse.suggestion.service.SuggestionGenerationService;
import com.stockpulse.suggestion.service.SuggestionQueryService;
import com.stockpulse.suggestion.model.SuggestionStatus;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Exposes read-only suggestion listing endpoints. */
@RestController
@RequestMapping("/suggestions")
@CrossOrigin(origins = "${frontend.origin:http://localhost:5173}")
public class SuggestionController {
    private final SuggestionQueryService service;
    private final SuggestionDecisionService decisionService;
    private final SuggestionGenerationService generationService;

    /** Creates the controller with the suggestion query service. */
    public SuggestionController(SuggestionQueryService service, SuggestionDecisionService decisionService,
                                SuggestionGenerationService generationService) {
        this.service = service;
        this.decisionService = decisionService;
        this.generationService = generationService;
    }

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

    /** Accepts a pending pricing suggestion and applies its price safely. */
    @PostMapping("/pricing/{id}/accept")
    public PricingSuggestionResponse acceptPricing(@PathVariable UUID id) {
        return PricingSuggestionResponse.from(decisionService.acceptPricing(id));
    }

    /** Rejects a pending pricing suggestion. */
    @PostMapping("/pricing/{id}/reject")
    public PricingSuggestionResponse rejectPricing(@PathVariable UUID id) {
        return PricingSuggestionResponse.from(decisionService.rejectPricing(id));
    }

    /** Accepts a pending reorder suggestion. */
    @PostMapping("/reorder/{id}/accept")
    public ReorderSuggestionResponse acceptReorder(@PathVariable UUID id) {
        return ReorderSuggestionResponse.from(decisionService.acceptReorder(id));
    }

    /** Rejects a pending reorder suggestion. */
    @PostMapping("/reorder/{id}/reject")
    public ReorderSuggestionResponse rejectReorder(@PathVariable UUID id) {
        return ReorderSuggestionResponse.from(decisionService.rejectReorder(id));
    }

    /** Re-evaluates a product immediately, useful for merchandising demos and manual review. */
    @PostMapping("/products/{productId}/generate")
    public ResponseEntity<Void> generate(@PathVariable String productId) {
        generationService.generateForProduct(productId);
        return ResponseEntity.status(HttpStatus.ACCEPTED).build();
    }

}
package com.stockpulse.suggestion.service;

import com.stockpulse.suggestion.dto.PricingSuggestionResponse;
import com.stockpulse.suggestion.dto.ReorderSuggestionResponse;
import com.stockpulse.suggestion.model.SuggestionStatus;
import com.stockpulse.suggestion.repository.PricingSuggestionRepository;
import com.stockpulse.suggestion.repository.ReorderSuggestionRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Provides read-only queries for persisted suggestions. */
@Service
public class SuggestionQueryService {
    private final PricingSuggestionRepository pricingRepository;
    private final ReorderSuggestionRepository reorderRepository;

    /** Creates the suggestion query service. */
    public SuggestionQueryService(PricingSuggestionRepository pricingRepository,
                                  ReorderSuggestionRepository reorderRepository) {
        this.pricingRepository = pricingRepository;
        this.reorderRepository = reorderRepository;
    }

    /** Lists pricing suggestions by lifecycle status, newest first. */
    @Transactional(readOnly = true)
    public List<PricingSuggestionResponse> pricing(SuggestionStatus status) {
        return pricingRepository.findByStatusOrderByCreatedAtDesc(status).stream()
                .map(PricingSuggestionResponse::from).toList();
    }

    /** Lists reorder suggestions by lifecycle status, newest first. */
    @Transactional(readOnly = true)
    public List<ReorderSuggestionResponse> reorder(SuggestionStatus status) {
        return reorderRepository.findByStatusOrderByCreatedAtDesc(status).stream()
                .map(ReorderSuggestionResponse::from).toList();
    }
}
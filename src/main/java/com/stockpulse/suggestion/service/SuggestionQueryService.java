package com.stockpulse.suggestion.service;

import com.stockpulse.suggestion.dto.PricingSuggestionResponse;
import com.stockpulse.suggestion.dto.ReorderSuggestionResponse;
import com.stockpulse.suggestion.model.SuggestionStatus;
import com.stockpulse.suggestion.repository.PricingSuggestionRepository;
import com.stockpulse.suggestion.repository.ReorderSuggestionRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SuggestionQueryService {
    private final PricingSuggestionRepository pricingRepository;
    private final ReorderSuggestionRepository reorderRepository;

    public SuggestionQueryService(PricingSuggestionRepository pricingRepository,
                                  ReorderSuggestionRepository reorderRepository) {
        this.pricingRepository = pricingRepository;
        this.reorderRepository = reorderRepository;
    }

    @Transactional(readOnly = true)
    public List<PricingSuggestionResponse> pricing(SuggestionStatus status) {
        return pricingRepository.findByStatusOrderByCreatedAtDesc(status).stream()
                .map(PricingSuggestionResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<ReorderSuggestionResponse> reorder(SuggestionStatus status) {
        return reorderRepository.findByStatusOrderByCreatedAtDesc(status).stream()
                .map(ReorderSuggestionResponse::from).toList();
    }
}
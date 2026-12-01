package com.stockpulse.suggestion.repository;

import com.stockpulse.suggestion.model.PricingSuggestion;
import com.stockpulse.suggestion.model.SuggestionStatus;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Persistence operations for pricing suggestions, including pending-item deduplication. */
public interface PricingSuggestionRepository extends JpaRepository<PricingSuggestion, UUID> {
    boolean existsByProductIdAndStatus(String productId, SuggestionStatus status);
    List<PricingSuggestion> findByStatusOrderByCreatedAtDesc(SuggestionStatus status);
}
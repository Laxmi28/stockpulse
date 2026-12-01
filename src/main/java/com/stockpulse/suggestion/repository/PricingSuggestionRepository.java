package com.stockpulse.suggestion.repository;

import com.stockpulse.suggestion.model.PricingSuggestion;
import com.stockpulse.suggestion.model.SuggestionStatus;
import com.stockpulse.engine.model.TriggerType;
import java.util.List;
import java.util.UUID;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Persistence operations for pricing suggestions, including pending-item deduplication. */
public interface PricingSuggestionRepository extends JpaRepository<PricingSuggestion, UUID> {
    boolean existsByProductIdAndStatus(String productId, SuggestionStatus status);
    boolean existsByProductIdAndTriggerTypeAndStatus(String productId, TriggerType triggerType, SuggestionStatus status);
    List<PricingSuggestion> findByStatusOrderByCreatedAtDesc(SuggestionStatus status);
    Optional<PricingSuggestion> findByIdAndStatus(UUID id, SuggestionStatus status);
}
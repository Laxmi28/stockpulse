package com.stockpulse.suggestion.repository;

import com.stockpulse.suggestion.model.ReorderSuggestion;
import com.stockpulse.suggestion.model.SuggestionStatus;
import com.stockpulse.engine.model.TriggerType;
import java.util.List;
import java.util.UUID;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Persistence operations for reorder suggestions, including pending-item deduplication. */
public interface ReorderSuggestionRepository extends JpaRepository<ReorderSuggestion, UUID> {
    boolean existsByProductIdAndStatus(String productId, SuggestionStatus status);
    boolean existsByProductIdAndTriggerTypeAndStatus(String productId, TriggerType triggerType, SuggestionStatus status);
    List<ReorderSuggestion> findByStatusOrderByCreatedAtDesc(SuggestionStatus status);
    Optional<ReorderSuggestion> findByIdAndStatus(UUID id, SuggestionStatus status);
}
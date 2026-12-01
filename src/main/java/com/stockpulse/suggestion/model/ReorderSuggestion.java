package com.stockpulse.suggestion.model;

import com.stockpulse.engine.model.TriggerType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
/** Persisted replenishment recommendation awaiting a business decision. */
public class ReorderSuggestion {
    @Id
    private UUID id;
    private String productId;
    @Enumerated(EnumType.STRING) private TriggerType triggerType;
    @Enumerated(EnumType.STRING) private SuggestionOrigin origin;
    private int currentStock;
    private int recommendedQty;
    private BigDecimal confidence;
    private String reasoning;
    @Enumerated(EnumType.STRING) private StrategyUsed strategyUsed;
    private boolean fallbackUsed;
    @Enumerated(EnumType.STRING) private SuggestionStatus status;
    private Instant createdAt;

    /** Constructor required by JPA. */
    protected ReorderSuggestion() { }

    /** Creates an automatically generated pending reorder suggestion. */
    public ReorderSuggestion(String productId, TriggerType triggerType, int currentStock,
                              int recommendedQty, BigDecimal confidence, String reasoning) {
        this(productId, triggerType, currentStock, recommendedQty, confidence, reasoning,
                StrategyUsed.RULE_BASED, false);
    }

    /** Creates a suggestion with the strategy and fallback metadata from the recommendation. */
    public ReorderSuggestion(String productId, TriggerType triggerType, int currentStock,
                              int recommendedQty, BigDecimal confidence, String reasoning,
                              StrategyUsed strategyUsed, boolean fallbackUsed) {
        this.id = UUID.randomUUID();
        this.productId = productId;
        this.triggerType = triggerType;
        this.origin = SuggestionOrigin.AUTO;
        this.currentStock = currentStock;
        this.recommendedQty = recommendedQty;
        this.confidence = confidence;
        this.reasoning = reasoning;
        this.strategyUsed = strategyUsed;
        this.fallbackUsed = fallbackUsed;
        this.status = SuggestionStatus.PENDING;
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public String getProductId() { return productId; }
    public TriggerType getTriggerType() { return triggerType; }
    public SuggestionOrigin getOrigin() { return origin; }
    public int getCurrentStock() { return currentStock; }
    public int getRecommendedQty() { return recommendedQty; }
    public BigDecimal getConfidence() { return confidence; }
    public String getReasoning() { return reasoning; }
    public StrategyUsed getStrategyUsed() { return strategyUsed; }
    public boolean isFallbackUsed() { return fallbackUsed; }
    public SuggestionStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }

    /** Marks this suggestion as accepted. */
    public void accept() {
        requirePending();
        status = SuggestionStatus.ACCEPTED;
    }

    /** Marks this suggestion as rejected. */
    public void reject() {
        requirePending();
        status = SuggestionStatus.REJECTED;
    }

    private void requirePending() {
        if (status != SuggestionStatus.PENDING) {
            throw new IllegalStateException("Suggestion is already decided");
        }
    }
}
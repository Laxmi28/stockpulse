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
        this.id = UUID.randomUUID();
        this.productId = productId;
        this.triggerType = triggerType;
        this.origin = SuggestionOrigin.AUTO;
        this.currentStock = currentStock;
        this.recommendedQty = recommendedQty;
        this.confidence = confidence;
        this.reasoning = reasoning;
        this.strategyUsed = StrategyUsed.RULE_BASED;
        this.fallbackUsed = false;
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
}
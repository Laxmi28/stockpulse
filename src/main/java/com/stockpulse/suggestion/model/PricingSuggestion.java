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
/** Persisted pricing recommendation awaiting a business decision. */
public class PricingSuggestion {
    @Id
    private UUID id;
    private String productId;
    @Enumerated(EnumType.STRING) private TriggerType triggerType;
    @Enumerated(EnumType.STRING) private SuggestionOrigin origin;
    private BigDecimal currentPrice;
    private BigDecimal recommendedPrice;
    private BigDecimal confidence;
    private String reasoning;
    @Enumerated(EnumType.STRING) private StrategyUsed strategyUsed;
    private boolean fallbackUsed;
    private String fallbackReason;
    @Enumerated(EnumType.STRING) private SuggestionStatus status;
    private Instant createdAt;

    /** Constructor required by JPA. */
    protected PricingSuggestion() { }

    /** Creates an automatically generated pending pricing suggestion. */
    public PricingSuggestion(String productId, TriggerType triggerType, BigDecimal currentPrice,
                              BigDecimal recommendedPrice, BigDecimal confidence, String reasoning) {
        this(productId, triggerType, currentPrice, recommendedPrice, confidence, reasoning,
                StrategyUsed.RULE_BASED, false);
    }

    /** Creates a suggestion with the strategy and fallback metadata from the recommendation. */
    public PricingSuggestion(String productId, TriggerType triggerType, BigDecimal currentPrice,
                              BigDecimal recommendedPrice, BigDecimal confidence, String reasoning,
                              StrategyUsed strategyUsed, boolean fallbackUsed) {
        this(productId, triggerType, currentPrice, recommendedPrice, confidence, reasoning,
                strategyUsed, fallbackUsed, null);
    }

    /** Creates a suggestion including the reason an AI response was replaced. */
    public PricingSuggestion(String productId, TriggerType triggerType, BigDecimal currentPrice,
                              BigDecimal recommendedPrice, BigDecimal confidence, String reasoning,
                              StrategyUsed strategyUsed, boolean fallbackUsed, String fallbackReason) {
        this.id = UUID.randomUUID();
        this.productId = productId;
        this.triggerType = triggerType;
        this.origin = SuggestionOrigin.AUTO;
        this.currentPrice = currentPrice;
        this.recommendedPrice = recommendedPrice;
        this.confidence = confidence;
        this.reasoning = reasoning;
        this.strategyUsed = strategyUsed;
        this.fallbackUsed = fallbackUsed;
        this.fallbackReason = fallbackReason;
        this.status = SuggestionStatus.PENDING;
        this.createdAt = Instant.now();
    }

    /** Creates a suggestion with an explicit automatic or manual origin. */
    public PricingSuggestion(String productId, TriggerType triggerType, SuggestionOrigin origin,
                             BigDecimal currentPrice, BigDecimal recommendedPrice, BigDecimal confidence,
                             String reasoning, StrategyUsed strategyUsed, boolean fallbackUsed) {
        this(productId, triggerType, currentPrice, recommendedPrice, confidence, reasoning, strategyUsed, fallbackUsed);
        this.origin = origin;
    }

    /** Creates a suggestion with explicit origin and fallback failure metadata. */
    public PricingSuggestion(String productId, TriggerType triggerType, SuggestionOrigin origin,
                             BigDecimal currentPrice, BigDecimal recommendedPrice, BigDecimal confidence,
                             String reasoning, StrategyUsed strategyUsed, boolean fallbackUsed,
                             String fallbackReason) {
        this(productId, triggerType, currentPrice, recommendedPrice, confidence, reasoning,
                strategyUsed, fallbackUsed, fallbackReason);
        this.origin = origin;
    }

    /** Returns this suggestion's identifier. */
    public UUID getId() { return id; }
    /** Returns the suggested product identifier. */
    public String getProductId() { return productId; }
    /** Returns the initiating trigger. */
    public TriggerType getTriggerType() { return triggerType; }
    /** Returns whether the suggestion was automatic or manual. */
    public SuggestionOrigin getOrigin() { return origin; }
    /** Returns the captured price used for stale-price protection. */
    public BigDecimal getCurrentPrice() { return currentPrice; }
    /** Returns the proposed price. */
    public BigDecimal getRecommendedPrice() { return recommendedPrice; }
    /** Returns model confidence in the price recommendation. */
    public BigDecimal getConfidence() { return confidence; }
    /** Returns plain-English recommendation reasoning. */
    public String getReasoning() { return reasoning; }
    /** Returns the strategy that produced the suggestion. */
    public StrategyUsed getStrategyUsed() { return strategyUsed; }
    /** Returns whether AI generation fell back to rules. */
    public boolean isFallbackUsed() { return fallbackUsed; }
    /** Returns the fallback failure reason, when applicable. */
    public String getFallbackReason() { return fallbackReason; }
    /** Returns the approval lifecycle status. */
    public SuggestionStatus getStatus() { return status; }
    /** Returns the creation timestamp. */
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
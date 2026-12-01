package com.stockpulse.suggestion.service;

import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.stockpulse.common.ConflictException;
import com.stockpulse.common.NotFoundException;
import com.stockpulse.engine.model.Recommendation;
import com.stockpulse.engine.model.TriggerDecision;
import com.stockpulse.engine.service.TriggerEvaluator;
import com.stockpulse.inventory.event.InventoryChangedEvent;
import com.stockpulse.product.model.Product;
import com.stockpulse.product.model.ProductStatus;
import com.stockpulse.product.repository.ProductRepository;
import com.stockpulse.suggestion.model.PricingSuggestion;
import com.stockpulse.suggestion.model.ReorderSuggestion;
import com.stockpulse.suggestion.model.SuggestionOrigin;
import com.stockpulse.suggestion.model.SuggestionStatus;
import com.stockpulse.suggestion.repository.PricingSuggestionRepository;
import com.stockpulse.suggestion.repository.ReorderSuggestionRepository;

/** Generates suggestions from committed inventory changes. */
@Service
public class SuggestionGenerationService {
    private static final Logger log = LoggerFactory.getLogger(SuggestionGenerationService.class);

    private final ProductRepository productRepository;
    private final PricingSuggestionRepository pricingRepository;
    private final ReorderSuggestionRepository reorderRepository;
    private final TriggerEvaluator triggerEvaluator;
    private final com.stockpulse.engine.service.StrategyHolder strategy;

    /** Creates the event-driven suggestion generation service. */
    public SuggestionGenerationService(ProductRepository productRepository,
                                       PricingSuggestionRepository pricingRepository,
                                       ReorderSuggestionRepository reorderRepository,
                                       TriggerEvaluator triggerEvaluator,
                                       com.stockpulse.engine.service.StrategyHolder strategy) {
        this.productRepository = productRepository;
        this.pricingRepository = pricingRepository;
        this.reorderRepository = reorderRepository;
        this.triggerEvaluator = triggerEvaluator;
        this.strategy = strategy;
    }

    /** Handles an inventory event asynchronously after its source transaction commits. */
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onInventoryChanged(InventoryChangedEvent event) {
        productRepository.findById(event.productId()).ifPresent(product -> generate(product));
    }

    /** Evaluates triggers and persists deduplicated pricing and reorder suggestions. */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void generate(Product product) {
        Optional<TriggerDecision> decision = triggerEvaluator.evaluate(product.getStockLevel(),
                product.getReorderThreshold(), product.getDemandVelocity());
        log.info("Trigger decision product={} lowStock={} velocity={} decision={}", product.getId(),
                product.getStockLevel() < product.getReorderThreshold(), product.getDemandVelocity(), decision);
        if (decision.isEmpty()) return;

        Recommendation recommendation = strategy.recommend(product, decision.get());
        if (!pricingRepository.existsByProductIdAndTriggerTypeAndStatus(product.getId(), decision.get().triggerType(), SuggestionStatus.PENDING)) {
            pricingRepository.save(new PricingSuggestion(product.getId(), decision.get().triggerType(),
                    product.getCurrentPrice(), recommendation.recommendedPrice(), recommendation.priceConfidence(),
                    recommendation.reasoning(), recommendation.strategyUsed(), recommendation.fallbackUsed(), recommendation.fallbackReason()));
            if (product.getStatus() == ProductStatus.ACTIVE) {
                product.transitionTo(ProductStatus.PRICE_REVIEW_PENDING);
                productRepository.save(product);
            }
        }
        if (!reorderRepository.existsByProductIdAndTriggerTypeAndStatus(product.getId(), decision.get().triggerType(), SuggestionStatus.PENDING)) {
            reorderRepository.save(new ReorderSuggestion(product.getId(), decision.get().triggerType(),
                    product.getStockLevel(), recommendation.reorderQuantity(), recommendation.reorderConfidence(),
                    recommendation.reasoning(), recommendation.strategyUsed(), recommendation.fallbackUsed(), recommendation.fallbackReason()));
        }
        log.info("Generated rule-based suggestions product={} trigger={}", product.getId(), decision.get().triggerType());
    }

    /** Generates suggestions immediately for a product requested by a user. */
    @Transactional
    public void generateForProduct(String productId) {
        productRepository.findById(productId)
                .ifPresentOrElse(product -> {
                            if (pricingRepository.existsByProductIdAndTriggerTypeAndStatus(productId,
                                    com.stockpulse.engine.model.TriggerType.MANUAL, SuggestionStatus.PENDING)
                                    || reorderRepository.existsByProductIdAndTriggerTypeAndStatus(productId,
                                    com.stockpulse.engine.model.TriggerType.MANUAL, SuggestionStatus.PENDING)) {
                                throw new ConflictException("A pending suggestion already exists for product: " + productId);
                            }
                            generate(product, new TriggerDecision(
                                    com.stockpulse.engine.model.TriggerType.MANUAL, false, false), SuggestionOrigin.MANUAL);
                        },
                        () -> { throw new NotFoundException("Product not found: " + productId); });
    }

    private void generate(Product product, TriggerDecision decision, SuggestionOrigin origin) {
        boolean pricingPending = pricingRepository.existsByProductIdAndTriggerTypeAndStatus(product.getId(), decision.triggerType(), SuggestionStatus.PENDING);
        boolean reorderPending = reorderRepository.existsByProductIdAndTriggerTypeAndStatus(product.getId(), decision.triggerType(), SuggestionStatus.PENDING);
        if (pricingPending && reorderPending) return;

        Recommendation recommendation = strategy.recommend(product, decision);
        if (!pricingPending) {
            pricingRepository.save(new PricingSuggestion(product.getId(), decision.triggerType(), origin,
                    product.getCurrentPrice(), recommendation.recommendedPrice(), recommendation.priceConfidence(),
                    recommendation.reasoning(), recommendation.strategyUsed(), recommendation.fallbackUsed(), recommendation.fallbackReason()));
            if (product.getStatus() == ProductStatus.ACTIVE) {
                product.transitionTo(ProductStatus.PRICE_REVIEW_PENDING);
                productRepository.save(product);
            }
        }
        if (!reorderPending) {
            reorderRepository.save(new ReorderSuggestion(product.getId(), decision.triggerType(), origin,
                    product.getStockLevel(), recommendation.reorderQuantity(), recommendation.reorderConfidence(),
                    recommendation.reasoning(), recommendation.strategyUsed(), recommendation.fallbackUsed(), recommendation.fallbackReason()));
        }
    }
}

package com.stockpulse.suggestion.service;

import com.stockpulse.common.ConflictException;
import com.stockpulse.common.NotFoundException;
import com.stockpulse.inventory.model.InventorySnapshot;
import com.stockpulse.inventory.model.SnapshotCause;
import com.stockpulse.inventory.repository.InventorySnapshotRepository;
import com.stockpulse.product.model.Product;
import com.stockpulse.product.model.ProductStatus;
import com.stockpulse.product.repository.ProductRepository;
import com.stockpulse.suggestion.model.PricingSuggestion;
import com.stockpulse.suggestion.model.ReorderSuggestion;
import com.stockpulse.suggestion.model.SuggestionStatus;
import com.stockpulse.suggestion.repository.PricingSuggestionRepository;
import com.stockpulse.suggestion.repository.ReorderSuggestionRepository;
import java.math.BigDecimal;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Applies human decisions to pending pricing and reorder suggestions. */
@Service
public class SuggestionDecisionService {
    private final PricingSuggestionRepository pricingRepository;
    private final ReorderSuggestionRepository reorderRepository;
    private final ProductRepository productRepository;
    private final InventorySnapshotRepository snapshotRepository;

    /** Creates the decision service with suggestion, product, and snapshot repositories. */
    public SuggestionDecisionService(PricingSuggestionRepository pricingRepository,
                                     ReorderSuggestionRepository reorderRepository,
                                     ProductRepository productRepository,
                                     InventorySnapshotRepository snapshotRepository) {
        this.pricingRepository = pricingRepository;
        this.reorderRepository = reorderRepository;
        this.productRepository = productRepository;
        this.snapshotRepository = snapshotRepository;
    }

    /** Accepts a pricing suggestion after enforcing the stale-price guard. */
    @Transactional
    public PricingSuggestion acceptPricing(UUID id) {
        PricingSuggestion suggestion = pendingPricing(id);
        Product product = product(suggestion.getProductId());
        if (product.getCurrentPrice().compareTo(suggestion.getCurrentPrice()) != 0) {
            throw new ConflictException("Pricing suggestion is stale; product price has changed");
        }
        product.applyPrice(suggestion.getRecommendedPrice());
        if (product.getStatus() == ProductStatus.PRICE_REVIEW_PENDING) {
            product.transitionTo(ProductStatus.ACTIVE);
        }
        suggestion.accept();
        productRepository.save(product);
        snapshotRepository.save(new InventorySnapshot(product.getId(), product.getStockLevel(),
                product.getDemandVelocity(), product.getCurrentPrice(), SnapshotCause.PRICE_CHANGE));
        return pricingRepository.save(suggestion);
    }

    /** Rejects a pending pricing suggestion without changing the product price. */
    @Transactional
    public PricingSuggestion rejectPricing(UUID id) {
        PricingSuggestion suggestion = pendingPricing(id);
        suggestion.reject();
        Product product = product(suggestion.getProductId());
        if (product.getStatus() == ProductStatus.PRICE_REVIEW_PENDING) {
            product.transitionTo(ProductStatus.ACTIVE);
            productRepository.save(product);
        }
        return pricingRepository.save(suggestion);
    }

    /** Accepts a pending reorder recommendation and receives its quantity into inventory. */
    @Transactional
    public ReorderSuggestion acceptReorder(UUID id) {
        ReorderSuggestion suggestion = pendingReorder(id);
        Product product = product(suggestion.getProductId());
        product.receiveReorder(suggestion.getRecommendedQty());
        suggestion.accept();
        ReorderSuggestion saved = reorderRepository.save(suggestion);
        productRepository.save(product);
        snapshotRepository.save(new InventorySnapshot(product.getId(), product.getStockLevel(),
                product.getDemandVelocity(), product.getCurrentPrice(), SnapshotCause.REORDER_APPROVAL));
        return saved;
    }

    /** Rejects a pending reorder recommendation. */
    @Transactional
    public ReorderSuggestion rejectReorder(UUID id) {
        ReorderSuggestion suggestion = pendingReorder(id);
        suggestion.reject();
        return reorderRepository.save(suggestion);
    }

    private PricingSuggestion pendingPricing(UUID id) {
        return pricingRepository.findByIdAndStatus(id, SuggestionStatus.PENDING)
                .orElseThrow(() -> new ConflictException("Pending pricing suggestion not found: " + id));
    }

    private ReorderSuggestion pendingReorder(UUID id) {
        return reorderRepository.findByIdAndStatus(id, SuggestionStatus.PENDING)
                .orElseThrow(() -> new ConflictException("Pending reorder suggestion not found: " + id));
    }

    private Product product(String id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Product not found: " + id));
    }
}
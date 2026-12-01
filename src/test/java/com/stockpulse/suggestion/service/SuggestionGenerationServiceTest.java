package com.stockpulse.suggestion.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.stockpulse.common.ConflictException;
import com.stockpulse.common.NotFoundException;
import com.stockpulse.engine.model.Recommendation;
import com.stockpulse.engine.model.TriggerType;
import com.stockpulse.engine.service.StrategyHolder;
import com.stockpulse.engine.service.TriggerEvaluator;
import com.stockpulse.product.model.Product;
import com.stockpulse.product.model.ProductStatus;
import com.stockpulse.product.repository.ProductRepository;
import com.stockpulse.suggestion.model.PricingSuggestion;
import com.stockpulse.suggestion.model.ReorderSuggestion;
import com.stockpulse.suggestion.model.SuggestionOrigin;
import com.stockpulse.suggestion.model.SuggestionStatus;
import com.stockpulse.suggestion.repository.PricingSuggestionRepository;
import com.stockpulse.suggestion.repository.ReorderSuggestionRepository;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SuggestionGenerationServiceTest {
    @Mock ProductRepository products;
    @Mock PricingSuggestionRepository pricing;
    @Mock ReorderSuggestionRepository reorder;
    @Mock StrategyHolder strategy;

    private final TriggerEvaluator triggers = new TriggerEvaluator(20);

    @Test
    void manualRequestCreatesBothSuggestionsWithManualMetadata() {
        Product product = product();
        Recommendation recommendation = new Recommendation(new BigDecimal("25.99"), BigDecimal.valueOf(.6),
                25, BigDecimal.valueOf(.7), "Review current inventory.");
        when(products.findById("PRD-003")).thenReturn(Optional.of(product));
        when(pricing.existsByProductIdAndTriggerTypeAndStatus("PRD-003", TriggerType.MANUAL, SuggestionStatus.PENDING)).thenReturn(false);
        when(reorder.existsByProductIdAndTriggerTypeAndStatus("PRD-003", TriggerType.MANUAL, SuggestionStatus.PENDING)).thenReturn(false);
        when(strategy.recommend(any(Product.class), any())).thenReturn(recommendation);

        service().generateForProduct("PRD-003");

        ArgumentCaptor<PricingSuggestion> prices = ArgumentCaptor.forClass(PricingSuggestion.class);
        ArgumentCaptor<ReorderSuggestion> reorders = ArgumentCaptor.forClass(ReorderSuggestion.class);
        verify(pricing).save(prices.capture());
        verify(reorder).save(reorders.capture());
        assertEquals(TriggerType.MANUAL, prices.getValue().getTriggerType());
        assertEquals(SuggestionOrigin.MANUAL, prices.getValue().getOrigin());
        assertEquals(TriggerType.MANUAL, reorders.getValue().getTriggerType());
        assertEquals(SuggestionOrigin.MANUAL, reorders.getValue().getOrigin());
        assertEquals(ProductStatus.PRICE_REVIEW_PENDING, product.getStatus());
        verify(products).save(product);
    }

    @Test
    void manualRequestRejectsDuplicatePendingSuggestions() {
        when(products.findById("PRD-003")).thenReturn(Optional.of(product()));
        when(pricing.existsByProductIdAndTriggerTypeAndStatus("PRD-003", TriggerType.MANUAL, SuggestionStatus.PENDING)).thenReturn(true);

        assertThrows(ConflictException.class, () -> service().generateForProduct("PRD-003"));
        verify(pricing, never()).save(any());
        verify(reorder, never()).save(any());
    }

    @Test
    void manualRequestRejectsUnknownProduct() {
        when(products.findById("MISSING")).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service().generateForProduct("MISSING"));
    }

    @Test
    void automaticGenerationSkipsProductWithoutTrigger() {
        Product product = new Product("PRD-003", "SKU-003", "T-Shirt", "apparel",
                new BigDecimal("24.99"), 20, 15, 3);

        service().generate(product);

        verify(strategy, never()).recommend(any(), any());
        verify(pricing, never()).save(any());
        verify(reorder, never()).save(any());
    }

    @Test
    void lowStockAndDemandSpikeUseSeparatePendingKeys() {
        Product product = product();
        Recommendation recommendation = new Recommendation(new BigDecimal("25.99"), BigDecimal.valueOf(.6),
                25, BigDecimal.valueOf(.7), "Review current inventory.");
        when(strategy.recommend(any(Product.class), any())).thenReturn(recommendation);
        when(pricing.existsByProductIdAndTriggerTypeAndStatus(any(), any(), any())).thenReturn(false);
        when(reorder.existsByProductIdAndTriggerTypeAndStatus(any(), any(), any())).thenReturn(false);
        service().generate(product);
        verify(pricing).save(any(PricingSuggestion.class));
        verify(reorder).save(any(ReorderSuggestion.class));
    }

    private SuggestionGenerationService service() {
        return new SuggestionGenerationService(products, pricing, reorder, triggers, strategy);
    }

    private Product product() {
        return new Product("PRD-003", "SKU-003", "T-Shirt", "apparel",
                new BigDecimal("24.99"), 8, 15, 3);
    }
}
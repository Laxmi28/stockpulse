package com.stockpulse.suggestion.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.stockpulse.common.ConflictException;
import com.stockpulse.engine.model.TriggerType;
import com.stockpulse.inventory.repository.InventorySnapshotRepository;
import com.stockpulse.product.model.Product;
import com.stockpulse.product.repository.ProductRepository;
import com.stockpulse.suggestion.model.PricingSuggestion;
import com.stockpulse.suggestion.model.ReorderSuggestion;
import com.stockpulse.suggestion.model.SuggestionStatus;
import com.stockpulse.suggestion.repository.PricingSuggestionRepository;
import com.stockpulse.suggestion.repository.ReorderSuggestionRepository;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SuggestionDecisionServiceTest {
    @Mock PricingSuggestionRepository pricing;
    @Mock ReorderSuggestionRepository reorder;
    @Mock ProductRepository products;
    @Mock InventorySnapshotRepository snapshots;

    @Test
    void acceptsFreshPriceAndWritesSnapshot() {
        Product product = new Product("PRD-003", "SKU", "T-Shirt", "apparel",
                new BigDecimal("24.99"), 8, 15, 3);
        PricingSuggestion suggestion = new PricingSuggestion("PRD-003", TriggerType.LOW_STOCK,
                new BigDecimal("24.99"), new BigDecimal("26.24"), BigDecimal.valueOf(.6), "reason");
        when(pricing.findByIdAndStatus(suggestion.getId(), SuggestionStatus.PENDING)).thenReturn(Optional.of(suggestion));
        when(products.findById("PRD-003")).thenReturn(Optional.of(product));
        when(pricing.save(suggestion)).thenReturn(suggestion);

        new SuggestionDecisionService(pricing, reorder, products, snapshots).acceptPricing(suggestion.getId());

        assertEquals(new BigDecimal("26.24"), product.getCurrentPrice());
        assertEquals(SuggestionStatus.ACCEPTED, suggestion.getStatus());
        verify(snapshots).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void rejectsStalePriceWithoutApplyingIt() {
        Product product = new Product("PRD-003", "SKU", "T-Shirt", "apparel",
                new BigDecimal("25.99"), 8, 15, 3);
        PricingSuggestion suggestion = new PricingSuggestion("PRD-003", TriggerType.LOW_STOCK,
                new BigDecimal("24.99"), new BigDecimal("26.24"), BigDecimal.valueOf(.6), "reason");
        when(pricing.findByIdAndStatus(suggestion.getId(), SuggestionStatus.PENDING)).thenReturn(Optional.of(suggestion));
        when(products.findById("PRD-003")).thenReturn(Optional.of(product));

        assertThrows(ConflictException.class, () -> new SuggestionDecisionService(
                pricing, reorder, products, snapshots).acceptPricing(suggestion.getId()));
        assertEquals(new BigDecimal("25.99"), product.getCurrentPrice());
        assertEquals(SuggestionStatus.PENDING, suggestion.getStatus());
    }

    @Test
    void acceptsReorderAndReceivesRecommendedQuantity() {
        Product product = new Product("PRD-003", "SKU", "T-Shirt", "apparel",
                new BigDecimal("24.99"), 8, 15, 3);
        ReorderSuggestion suggestion = new ReorderSuggestion("PRD-003", TriggerType.LOW_STOCK,
                8, 25, BigDecimal.valueOf(.7), "replenish stock");
        when(reorder.findByIdAndStatus(suggestion.getId(), SuggestionStatus.PENDING)).thenReturn(Optional.of(suggestion));
        when(products.findById("PRD-003")).thenReturn(Optional.of(product));
        when(reorder.save(suggestion)).thenReturn(suggestion);

        new SuggestionDecisionService(pricing, reorder, products, snapshots).acceptReorder(suggestion.getId());

        assertEquals(33, product.getStockLevel());
        assertEquals(SuggestionStatus.ACCEPTED, suggestion.getStatus());
        verify(products).save(product);
        verify(snapshots).save(org.mockito.ArgumentMatchers.any());
    }
}
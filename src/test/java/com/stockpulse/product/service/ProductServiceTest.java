package com.stockpulse.product.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import com.stockpulse.common.ConflictException;
import com.stockpulse.inventory.repository.InventorySnapshotRepository;
import com.stockpulse.product.dto.ProductResponse;
import com.stockpulse.product.model.Product;
import com.stockpulse.product.repository.ProductRepository;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {
    @Mock ProductRepository products;
    @Mock InventorySnapshotRepository snapshots;
    @Mock ApplicationEventPublisher events;

    @Test
    void orderReducesStockAndIncreasesVelocity() {
        Product product = new Product("id", "sku", "name", "cat", BigDecimal.ONE, 10, 3, 2);
        when(products.findById("id")).thenReturn(Optional.of(product));
        ProductResponse response = new ProductService(products, snapshots, events).order("id", 4);
        assertEquals(6, response.stockLevel());
        assertEquals(6, response.demandVelocity());
    }

    @Test
    void rejectsOrderLargerThanStock() {
        Product product = new Product("id", "sku", "name", "cat", BigDecimal.ONE, 2, 3, 1);
        when(products.findById("id")).thenReturn(Optional.of(product));
        assertThrows(ConflictException.class, () -> new ProductService(products, snapshots, events).order("id", 3));
    }
}
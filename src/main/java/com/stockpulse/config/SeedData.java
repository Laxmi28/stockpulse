package com.stockpulse.config;

import com.stockpulse.inventory.model.InventorySnapshot;
import com.stockpulse.inventory.model.SnapshotCause;
import com.stockpulse.inventory.repository.InventorySnapshotRepository;
import com.stockpulse.product.model.Product;
import com.stockpulse.product.repository.ProductRepository;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Loads the small demo catalog and its initial inventory snapshots. */
@Configuration
public class SeedData {
    @Bean
    /** Creates the startup runner that inserts demo data when the database is empty. */
    CommandLineRunner seed(ProductRepository products, InventorySnapshotRepository snapshots) {
        return args -> {
            if (products.count() > 0) return;
            List<Product> seeded = List.of(
                    new Product("PRD-001", "SKU-001", "Wireless Headphones", "electronics", new BigDecimal("79.99"), 42, 10, 4),
                    new Product("PRD-002", "SKU-002", "Desk Lamp", "home", new BigDecimal("34.99"), 28, 8, 3),
                    new Product("PRD-003", "SKU-003", "T-Shirt", "apparel", new BigDecimal("24.99"), 8, 15, 3),
                    new Product("PRD-007", "SKU-007", "Sneakers", "apparel", new BigDecimal("89.99"), 25, 10, 8),
                    new Product("PRD-008", "SKU-008", "Hoodie", "apparel", new BigDecimal("59.99"), 40, 12, 15)
            );
            products.saveAll(seeded);
            snapshots.saveAll(seeded.stream().map(product -> new InventorySnapshot(product.getId(), product.getStockLevel(),
                    product.getDemandVelocity(), product.getCurrentPrice(), SnapshotCause.SEED)).toList());
        };
    }
}
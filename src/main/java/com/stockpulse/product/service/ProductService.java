package com.stockpulse.product.service;

import com.stockpulse.common.ConflictException;
import com.stockpulse.common.NotFoundException;
import com.stockpulse.inventory.event.InventoryChangedEvent;
import com.stockpulse.inventory.model.InventorySnapshot;
import com.stockpulse.inventory.model.SnapshotCause;
import com.stockpulse.inventory.repository.InventorySnapshotRepository;
import com.stockpulse.product.dto.ProductResponse;
import com.stockpulse.product.model.Product;
import com.stockpulse.product.model.ProductStatus;
import com.stockpulse.product.repository.ProductRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.context.ApplicationEventPublisher;

/** Handles product queries and committed order changes. */
@Service
public class ProductService {
    private final ProductRepository productRepository;
    private final InventorySnapshotRepository snapshotRepository;
    private final ApplicationEventPublisher eventPublisher;

    /** Creates the product service and its persistence/event dependencies. */
    public ProductService(ProductRepository productRepository, InventorySnapshotRepository snapshotRepository,
                          ApplicationEventPublisher eventPublisher) {
        this.productRepository = productRepository;
        this.snapshotRepository = snapshotRepository;
        this.eventPublisher = eventPublisher;
    }

    /** Returns all products as API response objects. */
    @Transactional(readOnly = true)
    public List<ProductResponse> findAll() {
        return productRepository.findAll().stream().map(ProductResponse::from).toList();
    }

    /** Returns one product or throws when it does not exist. */
    @Transactional(readOnly = true)
    public ProductResponse findById(String id) {
        return ProductResponse.from(findProduct(id));
    }

    /** Returns inventory history for an existing product. */
    @Transactional(readOnly = true)
    public List<InventorySnapshot> snapshotsFor(String id) {
        findProduct(id);
        return snapshotRepository.findByProductIdOrderByCapturedAtDesc(id);
    }

    /** Applies an order, stores a snapshot, and publishes the inventory event. */
    @Transactional
    public ProductResponse order(String id, int quantity) {
        Product product = findProduct(id);
        if (product.getStatus() == ProductStatus.OUT_OF_STOCK) {
            throw new ConflictException("Product is out of stock");
        }
        if (quantity <= 0 || quantity > product.getStockLevel()) {
            throw new ConflictException("Order quantity must be positive and no greater than stock");
        }
        product.applyOrder(quantity);
        productRepository.save(product);
        snapshotRepository.save(new InventorySnapshot(product.getId(), product.getStockLevel(),
                product.getDemandVelocity(), product.getCurrentPrice(), SnapshotCause.ORDER));
        eventPublisher.publishEvent(new InventoryChangedEvent(product.getId(), product.getName(), product.getCategory(),
                product.getCurrentPrice(), product.getStockLevel(), product.getReorderThreshold(),
                product.getDemandVelocity()));
        return ProductResponse.from(product);
    }

    private Product findProduct(String id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Product not found: " + id));
    }
}
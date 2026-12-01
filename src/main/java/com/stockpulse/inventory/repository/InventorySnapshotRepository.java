package com.stockpulse.inventory.repository;

import com.stockpulse.inventory.model.InventorySnapshot;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/** Persistence operations for historical inventory observations. */
public interface InventorySnapshotRepository extends JpaRepository<InventorySnapshot, Long> {
    /** Finds a product's snapshots from newest to oldest. */
    List<InventorySnapshot> findByProductIdOrderByCapturedAtDesc(String productId);
}
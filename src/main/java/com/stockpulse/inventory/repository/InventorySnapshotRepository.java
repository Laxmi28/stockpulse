package com.stockpulse.inventory.repository;

import com.stockpulse.inventory.model.InventorySnapshot;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InventorySnapshotRepository extends JpaRepository<InventorySnapshot, Long> {
    List<InventorySnapshot> findByProductIdOrderByCapturedAtDesc(String productId);
}
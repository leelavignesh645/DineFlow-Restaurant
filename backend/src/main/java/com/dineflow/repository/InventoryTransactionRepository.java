package com.dineflow.repository;

import com.dineflow.entity.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface InventoryTransactionRepository extends JpaRepository<InventoryTransaction, Long> {
    List<InventoryTransaction> findTop50ByItemOrderByCreatedAtDesc(InventoryItem item);
    void deleteByItem(InventoryItem item);
}

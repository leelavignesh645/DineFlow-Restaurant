package com.dineflow.repository;

import com.dineflow.entity.InventoryItem;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface InventoryRepository extends JpaRepository<InventoryItem, Long> {
    List<InventoryItem> findAllByOrderByNameAsc();
    boolean existsByNameIgnoreCase(String name);
}

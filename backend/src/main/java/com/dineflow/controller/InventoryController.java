package com.dineflow.controller;

import com.dineflow.dto.request.*;
import com.dineflow.dto.response.InventoryTxDto;
import com.dineflow.entity.*;
import com.dineflow.service.InventoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/admin/inventory")
@RequiredArgsConstructor
public class InventoryController {
    private final InventoryService inventory;

    @GetMapping
    public List<InventoryItem> list() { return inventory.list(); }

    @GetMapping("/low-stock")
    public List<InventoryItem> lowStock() { return inventory.lowStock(); }

    @PostMapping
    public InventoryItem create(@AuthenticationPrincipal User u, @Valid @RequestBody InventoryRequest r) {
        return inventory.create(u, r);
    }

    @PutMapping("/{id}")
    public InventoryItem update(@PathVariable Long id, @Valid @RequestBody InventoryRequest r) {
        return inventory.update(id, r);
    }

    @PostMapping("/{id}/adjust")
    public InventoryItem adjust(@AuthenticationPrincipal User u, @PathVariable Long id, @Valid @RequestBody AdjustRequest r) {
        return inventory.adjust(u, id, r);
    }

    @GetMapping("/{id}/transactions")
    public List<InventoryTxDto> history(@PathVariable Long id) { return inventory.history(id); }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        inventory.delete(id);
        return ResponseEntity.noContent().build();
    }
}

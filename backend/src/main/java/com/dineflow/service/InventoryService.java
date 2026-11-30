package com.dineflow.service;

import com.dineflow.dto.request.*;
import com.dineflow.dto.response.InventoryTxDto;
import com.dineflow.entity.*;
import com.dineflow.exception.ApiException;
import com.dineflow.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class InventoryService {
    private final InventoryRepository items;
    private final InventoryTransactionRepository txs;
    private final NotificationService notifications;

    public List<InventoryItem> list() { return items.findAllByOrderByNameAsc(); }

    public List<InventoryItem> lowStock() {
        return items.findAllByOrderByNameAsc().stream().filter(InventoryItem::isLowStock).toList();
    }

    @Transactional
    public InventoryItem create(User actor, InventoryRequest r) {
        if (items.existsByNameIgnoreCase(r.name().trim()))
            throw new ApiException(HttpStatus.CONFLICT, "An inventory item with this name already exists");
        InventoryItem i = new InventoryItem();
        i.setName(r.name().trim());
        i.setUnit(r.unit().trim());
        i.setQuantity(r.quantity());
        i.setLowStockThreshold(r.lowStockThreshold());
        items.save(i);
        if (r.quantity().signum() > 0) log(i, r.quantity(), com.dineflow.enums.InventoryReason.RESTOCK, "Opening stock", actor);
        checkLow(i);
        return i;
    }

    @Transactional
    public InventoryItem update(Long id, InventoryRequest r) {
        InventoryItem i = get(id);
        i.setName(r.name().trim());
        i.setUnit(r.unit().trim());
        i.setLowStockThreshold(r.lowStockThreshold());
        i.setUpdatedAt(LocalDateTime.now());
        checkLow(i);
        return i;
    }

    @Transactional
    public InventoryItem adjust(User actor, Long id, AdjustRequest r) {
        InventoryItem i = get(id);
        if (r.change().signum() == 0) throw ApiException.bad("Change must not be zero");
        var updated = i.getQuantity().add(r.change());
        if (updated.signum() < 0) throw ApiException.bad("Not enough stock. Only " + i.getQuantity().stripTrailingZeros().toPlainString() + " " + i.getUnit() + " left");
        i.setQuantity(updated);
        i.setUpdatedAt(LocalDateTime.now());
        log(i, r.change(), r.reason(), r.note(), actor);
        checkLow(i);
        return i;
    }

    @Transactional
    public void delete(Long id) {
        InventoryItem i = get(id);
        txs.deleteByItem(i);
        items.delete(i);
    }

    public List<InventoryTxDto> history(Long id) {
        return txs.findTop50ByItemOrderByCreatedAtDesc(get(id)).stream().map(InventoryTxDto::of).toList();
    }

    private InventoryItem get(Long id) {
        return items.findById(id).orElseThrow(() -> ApiException.notFound("Inventory item not found"));
    }

    private void log(InventoryItem i, java.math.BigDecimal change, com.dineflow.enums.InventoryReason reason, String note, User actor) {
        InventoryTransaction t = new InventoryTransaction();
        t.setItem(i);
        t.setQuantityChange(change);
        t.setReason(reason);
        t.setNote(note);
        t.setCreatedBy(actor.getName());
        txs.save(t);
    }

    private void checkLow(InventoryItem i) {
        if (i.isLowStock()) {
            notifications.pushToStaff("Low stock: " + i.getName(),
                    "Only " + i.getQuantity().stripTrailingZeros().toPlainString() + " " + i.getUnit()
                            + " left (alert level " + i.getLowStockThreshold().stripTrailingZeros().toPlainString() + ").");
        }
    }
}

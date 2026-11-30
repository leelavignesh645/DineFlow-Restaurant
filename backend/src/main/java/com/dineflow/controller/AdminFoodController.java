package com.dineflow.controller;

import com.dineflow.dto.request.*;
import com.dineflow.entity.*;
import com.dineflow.service.FoodService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminFoodController {
    private final FoodService foods;

    @GetMapping("/foods")
    public List<Food> all() { return foods.all(); }

    @PostMapping("/foods")
    public Food create(@Valid @RequestBody FoodRequest r) { return foods.save(null, r); }

    @PutMapping("/foods/{id}")
    public Food update(@PathVariable Long id, @Valid @RequestBody FoodRequest r) { return foods.save(id, r); }

    @DeleteMapping("/foods/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        foods.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/categories")
    public Category createCategory(@Valid @RequestBody CategoryRequest r) { return foods.createCategory(r.name()); }
}

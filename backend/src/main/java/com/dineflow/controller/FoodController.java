package com.dineflow.controller;

import com.dineflow.entity.*;
import com.dineflow.service.FoodService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequiredArgsConstructor
public class FoodController {
    private final FoodService foods;

    @GetMapping("/api/foods")
    public List<Food> list(@RequestParam(required = false) String q,
                           @RequestParam(required = false) Boolean veg,
                           @RequestParam(required = false) Long categoryId,
                           @RequestParam(required = false) String sort) {
        return foods.search(q, veg, categoryId, sort);
    }

    @GetMapping("/api/foods/{id}")
    public Food get(@PathVariable Long id) { return foods.get(id); }

    @GetMapping("/api/categories")
    public List<Category> categories() { return foods.categories(); }
}

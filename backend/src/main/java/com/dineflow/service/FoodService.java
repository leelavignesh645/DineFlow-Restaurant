package com.dineflow.service;

import com.dineflow.dto.request.FoodRequest;
import com.dineflow.entity.*;
import com.dineflow.exception.ApiException;
import com.dineflow.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@RequiredArgsConstructor
public class FoodService {
    private final FoodRepository foods;
    private final CategoryRepository categories;
    private final CartItemRepository carts;
    private final FavouriteRepository favourites;

    @Cacheable(value = "foods", key = "'search:' + #q + '|' + #veg + '|' + #categoryId + '|' + #sort")
    public List<Food> search(String q, Boolean veg, Long categoryId, String sort) {
        Sort s = switch (sort == null ? "" : sort) {
            case "price_asc" -> Sort.by("price").ascending();
            case "price_desc" -> Sort.by("price").descending();
            default -> Sort.by("name").ascending();
        };
        return foods.search(q == null ? "" : q.trim(), veg, categoryId, s);
    }

    public List<Food> all() { return foods.findAll(Sort.by("id").descending()); }

    public Food get(Long id) {
        return foods.findById(id).orElseThrow(() -> ApiException.notFound("Food item not found"));
    }

    @Cacheable("categories")
    public List<Category> categories() { return categories.findAll(Sort.by("id")); }

    @CacheEvict(value = "categories", allEntries = true)
    public Category createCategory(String name) {
        if (categories.existsByNameIgnoreCase(name.trim())) throw ApiException.bad("Category already exists");
        Category c = new Category();
        c.setName(name.trim());
        return categories.save(c);
    }

    @Transactional
    @CacheEvict(value = "foods", allEntries = true)
    public Food save(Long id, FoodRequest r) {
        Food f = id == null ? new Food() : get(id);
        Category c = categories.findById(r.categoryId()).orElseThrow(() -> ApiException.bad("Category not found"));
        f.setName(r.name().trim());
        f.setDescription(r.description());
        f.setPrice(r.price());
        String img = r.imageUrl() == null ? "" : r.imageUrl().trim();
        if (!img.isEmpty() && !(img.startsWith("/uploads/") || img.startsWith("https://") || img.startsWith("http://"))) {
            throw ApiException.bad("Image must be an uploaded photo or an http(s) link");
        }
        f.setImageUrl(img.isEmpty() ? null : img);
        f.setVeg(r.veg());
        f.setAvailable(r.available());
        f.setPrepTimeMinutes(r.prepTimeMinutes());
        f.setCategory(c);
        return foods.save(f);
    }

    @Transactional
    @CacheEvict(value = "foods", allEntries = true)
    public void delete(Long id) {
        Food f = get(id);
        carts.deleteByFood(f);
        favourites.deleteByFood(f);
        foods.delete(f);
    }
}

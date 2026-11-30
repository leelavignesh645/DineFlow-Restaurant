package com.dineflow.controller;

import com.dineflow.entity.*;
import com.dineflow.service.FavouriteService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/favourites")
@RequiredArgsConstructor
public class FavouriteController {
    private final FavouriteService favourites;

    @GetMapping
    public List<Food> list(@AuthenticationPrincipal User u) { return favourites.list(u); }

    @PostMapping("/{foodId}")
    public ResponseEntity<Void> add(@AuthenticationPrincipal User u, @PathVariable Long foodId) {
        favourites.add(u, foodId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{foodId}")
    public ResponseEntity<Void> remove(@AuthenticationPrincipal User u, @PathVariable Long foodId) {
        favourites.remove(u, foodId);
        return ResponseEntity.noContent().build();
    }
}

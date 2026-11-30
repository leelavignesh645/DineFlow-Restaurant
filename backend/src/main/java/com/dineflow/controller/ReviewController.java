package com.dineflow.controller;

import com.dineflow.dto.request.ReviewRequest;
import com.dineflow.dto.response.ReviewResponse;
import com.dineflow.entity.User;
import com.dineflow.service.ReviewService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/foods/{foodId}/reviews")
@RequiredArgsConstructor
public class ReviewController {
    private final ReviewService reviews;

    @GetMapping
    public List<ReviewResponse> list(@PathVariable Long foodId, @AuthenticationPrincipal User viewer) {
        return reviews.list(foodId, viewer);
    }

    @PostMapping
    public ReviewResponse save(@AuthenticationPrincipal User u, @PathVariable Long foodId, @Valid @RequestBody ReviewRequest r) {
        return reviews.save(u, foodId, r.rating(), r.comment());
    }

    @DeleteMapping
    public ResponseEntity<Void> delete(@AuthenticationPrincipal User u, @PathVariable Long foodId) {
        reviews.deleteMine(u, foodId);
        return ResponseEntity.noContent().build();
    }
}

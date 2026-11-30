package com.dineflow.service;

import com.dineflow.dto.response.ReviewResponse;
import com.dineflow.entity.*;
import com.dineflow.exception.ApiException;
import com.dineflow.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReviewService {
    private final ReviewRepository reviews;
    private final FoodRepository foods;
    private final OrderItemRepository orderItems;

    @Transactional(readOnly = true)
    public List<ReviewResponse> list(Long foodId, User viewer) {
        Food f = food(foodId);
        return reviews.findByFoodOrderByCreatedAtDesc(f).stream()
                .map(r -> toResponse(r, viewer))
                .toList();
    }

    /** Creates the customer's review, or edits it if one already exists. Only for dishes the customer received. */
    @Transactional
    @CacheEvict(value = "foods", allEntries = true)
    public ReviewResponse save(User user, Long foodId, int rating, String comment) {
        Food f = food(foodId);
        if (orderItems.countDelivered(foodId, user) == 0) {
            throw ApiException.bad("You can review a dish after an order containing it has been delivered to you");
        }
        Review r = reviews.findByUserAndFood(user, f).orElseGet(() -> {
            Review n = new Review();
            n.setUser(user);
            n.setFood(f);
            return n;
        });
        r.setRating(rating);
        r.setComment(comment == null || comment.isBlank() ? null : comment.trim());
        r.setUpdatedAt(LocalDateTime.now());
        reviews.save(r);
        recompute(f);
        return toResponse(r, user);
    }

    @Transactional
    @CacheEvict(value = "foods", allEntries = true)
    public void deleteMine(User user, Long foodId) {
        Food f = food(foodId);
        reviews.findByUserAndFood(user, f).ifPresent(reviews::delete);
        reviews.flush();
        recompute(f);
    }

    private void recompute(Food f) {
        reviews.flush();
        Double avg = reviews.averageRating(f);
        f.setReviewCount((int) reviews.countByFood(f));
        f.setAvgRating(avg == null ? 0 : Math.round(avg * 10.0) / 10.0);
        foods.save(f);
    }

    private Food food(Long id) {
        return foods.findById(id).orElseThrow(() -> ApiException.notFound("Food item not found"));
    }

    private ReviewResponse toResponse(Review r, User viewer) {
        boolean mine = viewer != null && r.getUser().getId().equals(viewer.getId());
        return new ReviewResponse(r.getId(), r.getUser().getName(), r.getRating(), r.getComment(), r.getUpdatedAt(), mine);
    }
}

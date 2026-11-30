package com.dineflow.dto.response;

import com.dineflow.entity.CartItem;
import java.math.BigDecimal;

public record CartItemResponse(Long id, Long foodId, String name, BigDecimal price, String imageUrl,
                               boolean veg, boolean available, int quantity) {
    public static CartItemResponse of(CartItem c) {
        var f = c.getFood();
        return new CartItemResponse(c.getId(), f.getId(), f.getName(), f.getPrice(), f.getImageUrl(),
                f.isVeg(), f.isAvailable(), c.getQuantity());
    }
}

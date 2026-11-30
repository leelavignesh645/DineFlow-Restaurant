package com.dineflow.service;

import com.dineflow.dto.response.CartItemResponse;
import com.dineflow.entity.*;
import com.dineflow.exception.ApiException;
import com.dineflow.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CartService {
    private final CartItemRepository carts;
    private final FoodRepository foods;

    public List<CartItemResponse> list(User user) {
        return carts.findByUserOrderByIdAsc(user).stream().map(CartItemResponse::of).toList();
    }

    @Transactional
    public List<CartItemResponse> add(User user, Long foodId, int qty) {
        Food f = foods.findById(foodId).orElseThrow(() -> ApiException.notFound("Food item not found"));
        if (!f.isAvailable()) throw ApiException.bad(f.getName() + " is currently unavailable");
        CartItem item = carts.findByUserAndFood(user, f).orElseGet(() -> {
            CartItem n = new CartItem();
            n.setUser(user);
            n.setFood(f);
            return n;
        });
        item.setQuantity(Math.min(20, item.getQuantity() + qty));
        carts.save(item);
        return list(user);
    }

    @Transactional
    public List<CartItemResponse> setQuantity(User user, Long itemId, int qty) {
        CartItem item = owned(user, itemId);
        item.setQuantity(qty);
        carts.save(item);
        return list(user);
    }

    @Transactional
    public List<CartItemResponse> remove(User user, Long itemId) {
        carts.delete(owned(user, itemId));
        return list(user);
    }

    private CartItem owned(User user, Long itemId) {
        CartItem item = carts.findById(itemId).orElseThrow(() -> ApiException.notFound("Cart item not found"));
        if (!item.getUser().getId().equals(user.getId())) throw ApiException.notFound("Cart item not found");
        return item;
    }
}

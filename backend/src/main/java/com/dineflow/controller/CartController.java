package com.dineflow.controller;

import com.dineflow.dto.request.*;
import com.dineflow.dto.response.CartItemResponse;
import com.dineflow.entity.User;
import com.dineflow.service.CartService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
public class CartController {
    private final CartService cart;

    @GetMapping
    public List<CartItemResponse> list(@AuthenticationPrincipal User u) { return cart.list(u); }

    @PostMapping("/items")
    public List<CartItemResponse> add(@AuthenticationPrincipal User u, @Valid @RequestBody CartItemRequest r) {
        return cart.add(u, r.foodId(), r.quantity());
    }

    @PutMapping("/items/{id}")
    public List<CartItemResponse> update(@AuthenticationPrincipal User u, @PathVariable Long id,
                                         @Valid @RequestBody QuantityRequest r) {
        return cart.setQuantity(u, id, r.quantity());
    }

    @DeleteMapping("/items/{id}")
    public List<CartItemResponse> remove(@AuthenticationPrincipal User u, @PathVariable Long id) {
        return cart.remove(u, id);
    }
}

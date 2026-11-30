package com.dineflow.repository;

import com.dineflow.entity.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface CartItemRepository extends JpaRepository<CartItem, Long> {
    List<CartItem> findByUserOrderByIdAsc(User user);
    Optional<CartItem> findByUserAndFood(User user, Food food);
    void deleteByUser(User user);
    void deleteByFood(Food food);
}

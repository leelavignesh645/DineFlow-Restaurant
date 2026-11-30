package com.dineflow.repository;

import com.dineflow.entity.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.*;

public interface ReviewRepository extends JpaRepository<Review, Long> {
    List<Review> findByFoodOrderByCreatedAtDesc(Food food);
    Optional<Review> findByUserAndFood(User user, Food food);
    long countByFood(Food food);

    @Query("select avg(r.rating) from Review r where r.food = :food")
    Double averageRating(@Param("food") Food food);
}

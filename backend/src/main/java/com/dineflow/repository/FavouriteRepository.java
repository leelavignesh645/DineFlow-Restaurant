package com.dineflow.repository;

import com.dineflow.entity.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface FavouriteRepository extends JpaRepository<Favourite, Long> {
    List<Favourite> findByUserOrderByIdDesc(User user);
    boolean existsByUserAndFood(User user, Food food);
    void deleteByUserAndFood(User user, Food food);
    void deleteByFood(Food food);
}

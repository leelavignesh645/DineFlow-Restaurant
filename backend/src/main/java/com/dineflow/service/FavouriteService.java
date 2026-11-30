package com.dineflow.service;

import com.dineflow.entity.*;
import com.dineflow.exception.ApiException;
import com.dineflow.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@RequiredArgsConstructor
public class FavouriteService {
    private final FavouriteRepository favourites;
    private final FoodRepository foods;

    public List<Food> list(User user) {
        return favourites.findByUserOrderByIdDesc(user).stream().map(Favourite::getFood).toList();
    }

    @Transactional
    public void add(User user, Long foodId) {
        Food f = foods.findById(foodId).orElseThrow(() -> ApiException.notFound("Food item not found"));
        if (!favourites.existsByUserAndFood(user, f)) {
            Favourite fav = new Favourite();
            fav.setUser(user);
            fav.setFood(f);
            favourites.save(fav);
        }
    }

    @Transactional
    public void remove(User user, Long foodId) {
        foods.findById(foodId).ifPresent(f -> favourites.deleteByUserAndFood(user, f));
    }
}

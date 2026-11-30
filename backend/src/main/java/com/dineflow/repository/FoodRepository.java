package com.dineflow.repository;

import com.dineflow.entity.Food;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface FoodRepository extends JpaRepository<Food, Long> {
    @Query("select f from Food f where lower(f.name) like lower(concat('%', :q, '%')) " +
           "and (:veg is null or f.veg = :veg) and (:categoryId is null or f.category.id = :categoryId)")
    List<Food> search(@Param("q") String q, @Param("veg") Boolean veg,
                      @Param("categoryId") Long categoryId, Sort sort);
}

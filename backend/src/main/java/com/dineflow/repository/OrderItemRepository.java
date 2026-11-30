package com.dineflow.repository;

import com.dineflow.entity.*;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {
    /** Rows of [dish name, quantity sold, revenue]. */
    @Query("select i.foodName, sum(i.quantity), sum(i.price * i.quantity) from OrderItem i " +
           "where i.order.status <> com.dineflow.enums.OrderStatus.CANCELLED " +
           "and (i.order.paymentMethod = com.dineflow.enums.PaymentMethod.COD or i.order.paymentStatus = com.dineflow.enums.PaymentStatus.PAID) " +
           "group by i.foodName order by sum(i.quantity) desc")
    List<Object[]> topDishes(Pageable pageable);

    @Query("select count(i) from OrderItem i where i.foodId = :foodId and i.order.user = :user " +
           "and i.order.status = com.dineflow.enums.OrderStatus.DELIVERED")
    long countDelivered(@Param("foodId") Long foodId, @Param("user") User user);
}

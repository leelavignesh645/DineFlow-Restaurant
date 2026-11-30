package com.dineflow.repository;

import com.dineflow.entity.*;
import com.dineflow.enums.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

public interface OrderRepository extends JpaRepository<RestaurantOrder, Long> {

    /** "Live" = cash-on-delivery orders, or online orders that have been paid. Unpaid online orders are hidden from staff. */
    String LIVE = "(o.paymentMethod = com.dineflow.enums.PaymentMethod.COD or o.paymentStatus = com.dineflow.enums.PaymentStatus.PAID)";

    List<RestaurantOrder> findByUserOrderByCreatedAtDesc(User user);
    long countByUser(User user);
    List<RestaurantOrder> findByCreatedAtBetweenOrderByCreatedAtDesc(LocalDateTime from, LocalDateTime to);

    @Query("select o from RestaurantOrder o where " + LIVE + " order by o.createdAt desc")
    List<RestaurantOrder> findLive();

    @Query("select o from RestaurantOrder o where " + LIVE + " and o.status = :status order by o.createdAt desc")
    List<RestaurantOrder> findLiveByStatus(@Param("status") OrderStatus status);

    @Query("select o from RestaurantOrder o where " + LIVE + " and o.createdAt > :from and o.status <> com.dineflow.enums.OrderStatus.CANCELLED")
    List<RestaurantOrder> findLiveSince(@Param("from") LocalDateTime from);

    @Query("select count(o) from RestaurantOrder o where " + LIVE)
    long countLive();

    @Query("select count(o) from RestaurantOrder o where " + LIVE + " and o.status = :status")
    long countLiveByStatus(@Param("status") OrderStatus status);

    @Query("select count(o) from RestaurantOrder o where " + LIVE + " and o.status in :statuses")
    long countLiveByStatusIn(@Param("statuses") Collection<OrderStatus> statuses);

    @Query("select sum(o.total) from RestaurantOrder o where " + LIVE + " and o.status = :s")
    BigDecimal sumByStatus(@Param("s") OrderStatus s);

    @Query("select sum(o.total) from RestaurantOrder o where " + LIVE + " and o.createdAt >= :from and o.status <> com.dineflow.enums.OrderStatus.CANCELLED")
    BigDecimal sumSince(@Param("from") LocalDateTime from);
}

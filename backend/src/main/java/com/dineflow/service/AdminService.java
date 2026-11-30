package com.dineflow.service;

import com.dineflow.dto.request.*;
import com.dineflow.dto.response.UserDto;
import com.dineflow.entity.*;
import com.dineflow.enums.*;
import com.dineflow.exception.ApiException;
import com.dineflow.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminService {
    private final OrderRepository orders;
    private final OrderItemRepository orderItems;
    private final UserRepository users;
    private final CouponRepository coupons;
    private final PasswordEncoder encoder;

    // ----- dashboard -----
    public Map<String, Object> dashboard() {
        Map<String, Object> m = new LinkedHashMap<>();
        BigDecimal revenue = orders.sumByStatus(OrderStatus.DELIVERED);
        BigDecimal today = orders.sumSince(LocalDate.now().atStartOfDay());
        m.put("totalOrders", orders.countLive());
        m.put("revenue", revenue == null ? BigDecimal.ZERO : revenue);
        m.put("todaySales", today == null ? BigDecimal.ZERO : today);
        m.put("pending", orders.countLiveByStatusIn(List.of(OrderStatus.PLACED, OrderStatus.CONFIRMED, OrderStatus.PREPARING)));
        m.put("completed", orders.countLiveByStatus(OrderStatus.DELIVERED));
        m.put("cancelled", orders.countLiveByStatus(OrderStatus.CANCELLED));
        m.put("customers", users.countByRole(Role.CUSTOMER));

        List<Map<String, Object>> popular = new ArrayList<>();
        for (Object[] row : orderItems.topDishes(PageRequest.of(0, 5))) {
            popular.add(Map.of("name", row[0], "qty", ((Number) row[1]).longValue()));
        }
        m.put("popular", popular);

        LocalDate start = LocalDate.now().minusDays(6);
        Map<LocalDate, BigDecimal> byDay = orders
                .findLiveSince(start.atStartOfDay()).stream()
                .collect(Collectors.groupingBy(o -> o.getCreatedAt().toLocalDate(),
                        Collectors.reducing(BigDecimal.ZERO, RestaurantOrder::getTotal, BigDecimal::add)));
        List<Map<String, Object>> last7 = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            LocalDate d = start.plusDays(i);
            last7.add(Map.of("date", d.toString(), "total", byDay.getOrDefault(d, BigDecimal.ZERO)));
        }
        m.put("last7", last7);
        return m;
    }

    // ----- customers -----
    public List<UserDto> customers() {
        return users.findByRoleOrderByIdDesc(Role.CUSTOMER).stream().map(UserDto::of).toList();
    }

    @Transactional
    public UserDto toggleBlock(Long id) {
        User u = users.findById(id).orElseThrow(() -> ApiException.notFound("User not found"));
        if (u.getRole() != Role.CUSTOMER) throw ApiException.bad("Only customer accounts can be blocked");
        u.setBlocked(!u.isBlocked());
        return UserDto.of(u);
    }

    // ----- coupons -----
    public List<Coupon> coupons() { return coupons.findAll(Sort.by("id").descending()); }

    public List<Coupon> availableCoupons() {
        return coupons.findByActiveTrue().stream()
                .filter(c -> c.getExpiresAt() == null || !c.getExpiresAt().isBefore(LocalDate.now()))
                .filter(c -> c.getUsageLimit() == null || c.getUsedCount() < c.getUsageLimit())
                .toList();
    }

    @Transactional
    public Coupon createCoupon(CouponRequest r) {
        String code = r.code().trim().toUpperCase();
        if (coupons.findByCodeIgnoreCase(code).isPresent()) throw new ApiException(HttpStatus.CONFLICT, "Coupon code already exists");
        Coupon c = new Coupon();
        c.setCode(code);
        c.setDescription(r.description());
        c.setDiscountType(r.discountType());
        c.setDiscountValue(r.discountValue());
        c.setMinOrder(r.minOrder() == null ? BigDecimal.ZERO : r.minOrder());
        c.setMaxDiscount(r.maxDiscount());
        c.setExpiresAt(r.expiresAt());
        c.setUsageLimit(r.usageLimit());
        c.setFirstOrderOnly(r.firstOrderOnly());
        return coupons.save(c);
    }

    @Transactional
    public Coupon toggleCoupon(Long id) {
        Coupon c = coupons.findById(id).orElseThrow(() -> ApiException.notFound("Coupon not found"));
        c.setActive(!c.isActive());
        return c;
    }

    // ----- super admin: manage admins -----
    public List<UserDto> admins() {
        return users.findByRoleOrderByIdDesc(Role.ADMIN).stream().map(UserDto::of).toList();
    }

    @Transactional
    public UserDto createAdmin(RegisterRequest r) {
        String email = r.email().trim().toLowerCase();
        if (users.existsByEmail(email)) throw new ApiException(HttpStatus.CONFLICT, "Email is already registered");
        User u = new User();
        u.setName(r.name().trim());
        u.setEmail(email);
        u.setPassword(encoder.encode(r.password()));
        u.setRole(Role.ADMIN);
        u.setEmailVerified(true);
        return UserDto.of(users.save(u));
    }

    @Transactional
    public void deleteAdmin(Long id) {
        User u = users.findById(id).orElseThrow(() -> ApiException.notFound("User not found"));
        if (u.getRole() != Role.ADMIN) throw ApiException.bad("Only ADMIN accounts can be deleted here");
        users.delete(u);
    }
}

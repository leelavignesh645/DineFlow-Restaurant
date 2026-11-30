package com.dineflow.service;

import com.dineflow.dto.response.ReportTable;
import com.dineflow.entity.*;
import com.dineflow.enums.*;
import com.dineflow.exception.ApiException;
import com.dineflow.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ReportService {
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final OrderRepository orders;
    private final UserRepository users;
    private final OrderItemRepository orderItems;
    private final InventoryRepository inventory;

    @Transactional(readOnly = true)
    public ReportTable build(String type, String period, LocalDate from, LocalDate to) {
        return switch (type) {
            case "sales" -> sales(period, from, to);
            case "orders" -> ordersReport(from, to);
            case "customers" -> customers();
            case "best-sellers" -> bestSellers();
            case "inventory" -> inventoryReport();
            default -> throw ApiException.bad("Unknown report type: " + type);
        };
    }

    // ---- revenue / sales (daily, weekly or monthly) ----
    private ReportTable sales(String period, LocalDate from, LocalDate to) {
        List<RestaurantOrder> list = inRange(from, to).stream()
                .filter(o -> o.getStatus() != OrderStatus.CANCELLED && !o.isAwaitingPayment())
                .toList();
        Map<LocalDate, List<RestaurantOrder>> grouped = list.stream().collect(
                Collectors.groupingBy(o -> bucket(o.getCreatedAt().toLocalDate(), period), TreeMap::new, Collectors.toList()));

        List<List<Object>> rows = new ArrayList<>();
        for (Map.Entry<LocalDate, List<RestaurantOrder>> e : grouped.entrySet()) {
            rows.add(List.of(label(e.getKey(), period), e.getValue().size(),
                    sum(e.getValue(), RestaurantOrder::getDiscount), sum(e.getValue(), RestaurantOrder::getTotal)));
        }
        rows.add(List.of("TOTAL", list.size(), sum(list, RestaurantOrder::getDiscount), sum(list, RestaurantOrder::getTotal)));
        String name = period.equals("weekly") ? "Weekly" : period.equals("monthly") ? "Monthly" : "Daily";
        return new ReportTable(name + " sales report (" + from + " to " + to + ")",
                List.of("Period", "Orders", "Discounts (INR)", "Revenue (INR)"), rows);
    }

    // ---- order report ----
    private ReportTable ordersReport(LocalDate from, LocalDate to) {
        List<List<Object>> rows = new ArrayList<>();
        for (RestaurantOrder o : inRange(from, to)) {
            rows.add(List.of(o.getId(), o.getCreatedAt().format(DATE_TIME), o.getUser().getName(), o.getOrderType().name(),
                    o.getPaymentMethod().name(), o.getPaymentStatus() == null ? "-" : o.getPaymentStatus().name(),
                    o.getStatus().name(), money(o.getTotal())));
        }
        return new ReportTable("Order report (" + from + " to " + to + ")",
                List.of("Order #", "Placed at", "Customer", "Type", "Payment", "Payment status", "Status", "Total (INR)"), rows);
    }

    // ---- customer report ----
    private ReportTable customers() {
        Map<Long, List<RestaurantOrder>> byUser = orders.findLive().stream()
                .filter(o -> o.getStatus() != OrderStatus.CANCELLED)
                .collect(Collectors.groupingBy(o -> o.getUser().getId()));
        List<List<Object>> rows = new ArrayList<>();
        for (User u : users.findByRoleOrderByIdDesc(Role.CUSTOMER)) {
            List<RestaurantOrder> os = byUser.getOrDefault(u.getId(), List.of());
            rows.add(List.of(u.getName(), u.getEmail(), u.getCreatedAt().toLocalDate().toString(),
                    u.isBlocked() ? "Blocked" : "Active", os.size(), sum(os, RestaurantOrder::getTotal)));
        }
        return new ReportTable("Customer report",
                List.of("Name", "Email", "Joined", "Status", "Orders", "Total spent (INR)"), rows);
    }

    // ---- best sellers ----
    private ReportTable bestSellers() {
        List<List<Object>> rows = new ArrayList<>();
        int rank = 1;
        for (Object[] row : orderItems.topDishes(PageRequest.of(0, 20))) {
            rows.add(List.of(rank++, String.valueOf(row[0]), ((Number) row[1]).longValue(), money(new BigDecimal(row[2].toString()))));
        }
        return new ReportTable("Best-selling dishes (all time)", List.of("Rank", "Dish", "Quantity sold", "Revenue (INR)"), rows);
    }

    // ---- inventory ----
    private ReportTable inventoryReport() {
        List<List<Object>> rows = new ArrayList<>();
        for (InventoryItem i : inventory.findAllByOrderByNameAsc()) {
            rows.add(List.of(i.getName(), i.getUnit(), i.getQuantity().stripTrailingZeros().toPlainString(),
                    i.getLowStockThreshold().stripTrailingZeros().toPlainString(), i.isLowStock() ? "LOW" : "OK"));
        }
        return new ReportTable("Inventory report", List.of("Item", "Unit", "In stock", "Alert level", "Status"), rows);
    }

    // ---- helpers ----
    private List<RestaurantOrder> inRange(LocalDate from, LocalDate to) {
        return orders.findByCreatedAtBetweenOrderByCreatedAtDesc(from.atStartOfDay(), to.plusDays(1).atStartOfDay());
    }

    private LocalDate bucket(LocalDate d, String period) {
        return switch (period) {
            case "weekly" -> d.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            case "monthly" -> d.withDayOfMonth(1);
            default -> d;
        };
    }

    private String label(LocalDate d, String period) {
        return switch (period) {
            case "weekly" -> "Week of " + d;
            case "monthly" -> d.getYear() + "-" + String.format("%02d", d.getMonthValue());
            default -> d.toString();
        };
    }

    private BigDecimal sum(List<RestaurantOrder> list, Function<RestaurantOrder, BigDecimal> f) {
        return money(list.stream().map(f).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add));
    }

    private BigDecimal money(BigDecimal v) {
        return (v == null ? BigDecimal.ZERO : v).setScale(2, RoundingMode.HALF_UP);
    }
}

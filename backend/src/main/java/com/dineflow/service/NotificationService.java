package com.dineflow.service;

import com.dineflow.dto.response.NotificationDto;
import com.dineflow.entity.*;
import com.dineflow.enums.*;
import com.dineflow.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.ArrayList;
import java.util.List;

/** In-app notifications (the bell icon) plus the matching emails for important order events. */
@Service
@RequiredArgsConstructor
public class NotificationService {
    private final NotificationRepository repo;
    private final UserRepository users;
    private final EmailService mailer;

    @Transactional
    public void push(User user, String title, String message) {
        Notification n = new Notification();
        n.setUser(user);
        n.setTitle(title);
        n.setMessage(message);
        repo.save(n);
    }

    @Transactional
    public void pushToStaff(String title, String message) {
        List<User> staff = new ArrayList<>(users.findByRoleOrderByIdDesc(Role.ADMIN));
        staff.addAll(users.findByRoleOrderByIdDesc(Role.SUPER_ADMIN));
        for (User s : staff) push(s, title, message);
    }

    @Transactional(readOnly = true)
    public List<NotificationDto> list(User user) {
        return repo.findTop30ByUserOrderByCreatedAtDesc(user).stream().map(NotificationDto::of).toList();
    }

    @Transactional
    public void markAllSeen(User user) {
        repo.findByUserAndSeenFalse(user).forEach(n -> n.setSeen(true));
    }

    // ----- order events -----
    @Transactional
    public void orderConfirmed(RestaurantOrder o) {
        User u = o.getUser();
        push(u, "Order #" + o.getId() + " placed", "We received your order (Rs. " + o.getTotal() + "). We'll keep you updated.");
        pushToStaff("New order #" + o.getId(), u.getName() + " · Rs. " + o.getTotal() + " · " + o.getOrderType());
        mailer.send(u.getEmail(), "Your DineFlow order #" + o.getId(),
                "Hi " + u.getName() + ",\n\nThanks for your order! Total: Rs. " + o.getTotal()
                        + ".\nYou can track it any time in My Orders.\n\n- DineFlow");
    }

    @Transactional
    public void orderStatusChanged(RestaurantOrder o) {
        User u = o.getUser();
        String status = o.getStatus().name().replace('_', ' ').toLowerCase();
        push(u, "Order #" + o.getId() + " update", "Your order is now: " + status);
        if (o.getStatus() == OrderStatus.DELIVERED || o.getStatus() == OrderStatus.CANCELLED) {
            mailer.send(u.getEmail(), "Your DineFlow order #" + o.getId() + " is " + status,
                    "Hi " + u.getName() + ",\n\nYour order #" + o.getId() + " is now " + status + ".\n\n- DineFlow");
        }
    }
}

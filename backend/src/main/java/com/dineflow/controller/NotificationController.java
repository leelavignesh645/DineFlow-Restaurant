package com.dineflow.controller;

import com.dineflow.dto.response.NotificationDto;
import com.dineflow.entity.User;
import com.dineflow.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {
    private final NotificationService notifications;

    @GetMapping
    public List<NotificationDto> list(@AuthenticationPrincipal User u) { return notifications.list(u); }

    @PutMapping("/read-all")
    public ResponseEntity<Void> readAll(@AuthenticationPrincipal User u) {
        notifications.markAllSeen(u);
        return ResponseEntity.noContent().build();
    }
}

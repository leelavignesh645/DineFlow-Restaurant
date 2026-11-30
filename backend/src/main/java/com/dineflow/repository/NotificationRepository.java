package com.dineflow.repository;

import com.dineflow.entity.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findTop30ByUserOrderByCreatedAtDesc(User user);
    List<Notification> findByUserAndSeenFalse(User user);
}

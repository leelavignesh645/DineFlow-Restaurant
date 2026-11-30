package com.dineflow.repository;

import com.dineflow.entity.User;
import com.dineflow.enums.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);
    List<User> findByRoleOrderByIdDesc(Role role);
    long countByRole(Role role);
}

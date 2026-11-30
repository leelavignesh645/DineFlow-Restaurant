package com.dineflow.repository;

import com.dineflow.entity.*;
import com.dineflow.enums.TokenType;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface VerificationTokenRepository extends JpaRepository<VerificationToken, Long> {
    Optional<VerificationToken> findByToken(String token);
    void deleteByUserAndType(User user, TokenType type);
}

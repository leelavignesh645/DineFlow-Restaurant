package com.dineflow.security;

import com.dineflow.entity.User;
import com.dineflow.enums.Role;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {
    private static final String SECRET = "unit-test-secret-that-is-at-least-32-bytes-long!!";

    private User user() {
        User u = new User();
        u.setEmail("jane@dineflow.com");
        u.setRole(Role.CUSTOMER);
        return u;
    }

    @Test
    void tokenRoundTripReturnsEmail() {
        JwtService jwt = new JwtService(SECRET, 60_000);
        assertEquals("jane@dineflow.com", jwt.subject(jwt.generate(user())));
    }

    @Test
    void tamperedTokenIsRejected() {
        JwtService jwt = new JwtService(SECRET, 60_000);
        String token = jwt.generate(user());
        assertThrows(JwtException.class, () -> jwt.subject(token + "x"));
    }

    @Test
    void tokenSignedWithAnotherKeyIsRejected() {
        String token = new JwtService("another-secret-another-secret-another-secret!", 60_000).generate(user());
        assertThrows(JwtException.class, () -> new JwtService(SECRET, 60_000).subject(token));
    }

    @Test
    void expiredTokenIsRejected() {
        JwtService jwt = new JwtService(SECRET, -1_000);
        String token = jwt.generate(user());
        assertThrows(JwtException.class, () -> jwt.subject(token));
    }
}

package com.dineflow.service;

import com.dineflow.dto.request.*;
import com.dineflow.dto.response.AuthResponse;
import com.dineflow.entity.User;
import com.dineflow.exception.ApiException;
import com.dineflow.repository.*;
import com.dineflow.security.JwtService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {
    @Mock UserRepository users;
    @Mock PasswordEncoder encoder;
    @Mock JwtService jwt;
    @Mock VerificationTokenRepository tokens;
    @Mock EmailService mailer;
    @Spy ObjectMapper mapper = new ObjectMapper();
    @InjectMocks AuthService auth;

    private User user(String email, boolean blocked) {
        User u = new User();
        u.setName("Test");
        u.setEmail(email);
        u.setPassword("hash");
        u.setBlocked(blocked);
        return u;
    }

    @Test
    void registerRejectsDuplicateEmail() {
        when(users.existsByEmail("a@b.com")).thenReturn(true);
        ApiException e = assertThrows(ApiException.class, () -> auth.register(new RegisterRequest("A", "a@b.com", "secret1")));
        assertEquals(HttpStatus.CONFLICT, e.getStatus());
    }

    @Test
    void registerCreatesUserAndSendsVerificationEmail() {
        when(users.existsByEmail("new@b.com")).thenReturn(false);
        when(encoder.encode("secret1")).thenReturn("hashed");
        when(jwt.generate(any())).thenReturn("jwt-token");

        AuthResponse res = auth.register(new RegisterRequest("New User", "New@B.com", "secret1"));

        assertEquals("jwt-token", res.token());
        assertEquals("new@b.com", res.user().email());
        verify(mailer).send(eq("new@b.com"), contains("Verify"), contains("verify-email?token="));
    }

    @Test
    void loginRejectsWrongPassword() {
        when(users.findByEmail("a@b.com")).thenReturn(Optional.of(user("a@b.com", false)));
        when(encoder.matches("wrong", "hash")).thenReturn(false);
        ApiException e = assertThrows(ApiException.class, () -> auth.login(new LoginRequest("a@b.com", "wrong")));
        assertEquals(HttpStatus.UNAUTHORIZED, e.getStatus());
    }

    @Test
    void loginRejectsUnknownEmail() {
        when(users.findByEmail("x@b.com")).thenReturn(Optional.empty());
        ApiException e = assertThrows(ApiException.class, () -> auth.login(new LoginRequest("x@b.com", "pw")));
        assertEquals(HttpStatus.UNAUTHORIZED, e.getStatus());
    }

    @Test
    void loginRejectsBlockedUser() {
        when(users.findByEmail("a@b.com")).thenReturn(Optional.of(user("a@b.com", true)));
        when(encoder.matches("pw", "hash")).thenReturn(true);
        ApiException e = assertThrows(ApiException.class, () -> auth.login(new LoginRequest("a@b.com", "pw")));
        assertEquals(HttpStatus.FORBIDDEN, e.getStatus());
    }

    @Test
    void forgotPasswordForUnknownEmailDoesNothingAndDoesNotFail() {
        when(users.findByEmail("ghost@b.com")).thenReturn(Optional.empty());
        assertDoesNotThrow(() -> auth.forgotPassword("ghost@b.com"));
        verifyNoInteractions(mailer);
    }

    @Test
    void googleLoginFailsClearlyWhenNotConfigured() {
        ApiException e = assertThrows(ApiException.class, () -> auth.googleLogin("some-token"));
        assertTrue(e.getMessage().contains("not configured"));
    }
}

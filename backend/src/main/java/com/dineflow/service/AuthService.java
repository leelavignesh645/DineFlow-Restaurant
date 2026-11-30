package com.dineflow.service;

import com.dineflow.dto.request.*;
import com.dineflow.dto.response.*;
import com.dineflow.entity.*;
import com.dineflow.enums.*;
import com.dineflow.exception.ApiException;
import com.dineflow.repository.*;
import com.dineflow.security.JwtService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final VerificationTokenRepository tokens;
    private final EmailService mailer;
    private final ObjectMapper mapper;

    private final HttpClient http = HttpClient.newHttpClient();
    private final SecureRandom random = new SecureRandom();

    @Value("${app.frontend-url:http://localhost:5173}")
    private String frontendUrl;
    @Value("${app.google.client-id:}")
    private String googleClientId;

    // ---------- register / login ----------
    @Transactional
    public AuthResponse register(RegisterRequest r) {
        String address = r.email().trim().toLowerCase();
        if (users.existsByEmail(address)) {
            throw new ApiException(HttpStatus.CONFLICT, "Email is already registered");
        }
        User u = new User();
        u.setName(r.name().trim());
        u.setEmail(address);
        u.setPassword(encoder.encode(r.password()));
        users.save(u);
        sendVerification(u);
        return new AuthResponse(jwt.generate(u), UserDto.of(u));
    }

    public AuthResponse login(LoginRequest r) {
        User u = users.findByEmail(r.email().trim().toLowerCase())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));
        if (!encoder.matches(r.password(), u.getPassword())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }
        if (u.isBlocked()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Your account has been blocked");
        }
        return new AuthResponse(jwt.generate(u), UserDto.of(u));
    }

    // ---------- Google sign-in (ID token flow) ----------
    @Transactional
    public AuthResponse googleLogin(String idToken) {
        if (googleClientId == null || googleClientId.isBlank()) {
            throw ApiException.bad("Google login is not configured on the server");
        }
        JsonNode parsed;
        try {
            HttpRequest req = HttpRequest.newBuilder(URI.create(
                            "https://oauth2.googleapis.com/tokeninfo?id_token=" + URLEncoder.encode(idToken, StandardCharsets.UTF_8)))
                    .timeout(Duration.ofSeconds(10)).GET().build();
            HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() != 200) throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid Google sign-in");
            parsed = mapper.readTree(res.body());
        } catch (IOException | InterruptedException e) {
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Could not reach Google. Please try again.");
        }
        final JsonNode claims = parsed;
        if (!googleClientId.equals(claims.path("aud").asText())
                || !"true".equals(claims.path("email_verified").asText())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid Google sign-in");
        }
        final String address = claims.path("email").asText("").toLowerCase();
        if (address.isBlank()) throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid Google sign-in");

        User u = users.findByEmail(address).orElseGet(() -> {
            User n = new User();
            n.setName(claims.path("name").asText(address));
            n.setEmail(address);
            n.setPassword(encoder.encode(UUID.randomUUID().toString()));
            n.setEmailVerified(true);
            return users.save(n);
        });
        if (u.isBlocked()) throw new ApiException(HttpStatus.FORBIDDEN, "Your account has been blocked");
        if (!u.isEmailVerified()) u.setEmailVerified(true);
        return new AuthResponse(jwt.generate(u), UserDto.of(u));
    }

    // ---------- email verification ----------
    @Transactional
    public void verifyEmail(String token) {
        VerificationToken t = useToken(token, TokenType.EMAIL_VERIFY);
        t.getUser().setEmailVerified(true);
    }

    @Transactional
    public void resendVerification(User principal) {
        User u = load(principal);
        if (u.isEmailVerified()) throw ApiException.bad("Your email is already verified");
        sendVerification(u);
    }

    // ---------- forgot / reset / change password ----------
    @Transactional
    public void forgotPassword(String emailAddress) {
        // Always behaves the same so attackers cannot discover which emails are registered.
        users.findByEmail(emailAddress.trim().toLowerCase()).ifPresent(u -> {
            tokens.deleteByUserAndType(u, TokenType.PASSWORD_RESET);
            VerificationToken t = newToken(u, TokenType.PASSWORD_RESET, Duration.ofHours(1));
            mailer.send(u.getEmail(), "Reset your DineFlow password",
                    "Hi " + u.getName() + ",\n\nUse this link to choose a new password (valid for 1 hour):\n"
                            + frontendUrl + "/reset-password?token=" + t.getToken()
                            + "\n\nIf you did not ask for this, you can ignore this email.");
        });
    }

    @Transactional
    public void resetPassword(String token, String newPassword) {
        VerificationToken t = useToken(token, TokenType.PASSWORD_RESET);
        t.getUser().setPassword(encoder.encode(newPassword));
        t.getUser().setEmailVerified(true);
    }

    @Transactional
    public void changePassword(User principal, String current, String next) {
        User u = load(principal);
        if (!encoder.matches(current, u.getPassword())) throw ApiException.bad("Current password is incorrect");
        u.setPassword(encoder.encode(next));
    }

    @Transactional
    public UserDto updateProfile(User principal, String name) {
        User u = load(principal);
        u.setName(name.trim());
        return UserDto.of(u);
    }

    // ---------- helpers ----------
    private User load(User principal) {
        return users.findById(principal.getId()).orElseThrow(() -> ApiException.notFound("User not found"));
    }

    private void sendVerification(User u) {
        tokens.deleteByUserAndType(u, TokenType.EMAIL_VERIFY);
        VerificationToken t = newToken(u, TokenType.EMAIL_VERIFY, Duration.ofHours(24));
        mailer.send(u.getEmail(), "Verify your DineFlow email",
                "Hi " + u.getName() + ",\n\nWelcome to DineFlow! Please confirm your email address:\n"
                        + frontendUrl + "/verify-email?token=" + t.getToken()
                        + "\n\nThis link is valid for 24 hours.");
    }

    private VerificationToken newToken(User u, TokenType type, Duration validFor) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        VerificationToken t = new VerificationToken();
        t.setToken(Base64.getUrlEncoder().withoutPadding().encodeToString(bytes));
        t.setUser(u);
        t.setType(type);
        t.setExpiresAt(LocalDateTime.now().plus(validFor));
        tokens.save(t);
        return t;
    }

    private VerificationToken useToken(String token, TokenType type) {
        VerificationToken t = tokens.findByToken(token)
                .orElseThrow(() -> ApiException.bad("This link is invalid or has expired"));
        if (t.getType() != type || t.isUsed() || t.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw ApiException.bad("This link is invalid or has expired");
        }
        t.setUsed(true);
        return t;
    }
}

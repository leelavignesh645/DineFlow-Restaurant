package com.dineflow.controller;

import com.dineflow.dto.request.*;
import com.dineflow.dto.response.*;
import com.dineflow.entity.User;
import com.dineflow.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService auth;

    @PostMapping("/register")
    public AuthResponse register(@Valid @RequestBody RegisterRequest r) { return auth.register(r); }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest r) { return auth.login(r); }

    @PostMapping("/google")
    public AuthResponse google(@Valid @RequestBody GoogleLoginRequest r) { return auth.googleLogin(r.idToken()); }

    @GetMapping("/me")
    public UserDto me(@AuthenticationPrincipal User user) { return UserDto.of(user); }

    @PutMapping("/profile")
    public UserDto profile(@AuthenticationPrincipal User user, @Valid @RequestBody ProfileRequest r) {
        return auth.updateProfile(user, r.name());
    }

    @GetMapping("/verify-email")
    public Map<String, String> verify(@RequestParam String token) {
        auth.verifyEmail(token);
        return Map.of("message", "Email verified. Thank you!");
    }

    @PostMapping("/resend-verification")
    public Map<String, String> resend(@AuthenticationPrincipal User user) {
        auth.resendVerification(user);
        return Map.of("message", "Verification email sent");
    }

    @PostMapping("/forgot-password")
    public Map<String, String> forgot(@Valid @RequestBody ForgotPasswordRequest r) {
        auth.forgotPassword(r.email());
        return Map.of("message", "If that email is registered, a reset link has been sent");
    }

    @PostMapping("/reset-password")
    public Map<String, String> reset(@Valid @RequestBody ResetPasswordRequest r) {
        auth.resetPassword(r.token(), r.password());
        return Map.of("message", "Password updated. You can log in now.");
    }

    @PostMapping("/change-password")
    public Map<String, String> change(@AuthenticationPrincipal User user, @Valid @RequestBody ChangePasswordRequest r) {
        auth.changePassword(user, r.currentPassword(), r.newPassword());
        return Map.of("message", "Password changed");
    }
}

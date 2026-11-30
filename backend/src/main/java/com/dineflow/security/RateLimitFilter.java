package com.dineflow.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Simple in-memory sliding-window limiter per client IP (use Redis/API gateway when running several servers). */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RateLimitFilter extends OncePerRequestFilter {
    private static final long WINDOW_MS = 60_000;
    private final Map<String, Deque<Long>> hits = new ConcurrentHashMap<>();

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        int limit = limitFor(req.getMethod(), req.getRequestURI());
        if (limit > 0) {
            if (hits.size() > 10_000) hits.clear();
            String key = req.getRemoteAddr() + "|" + req.getRequestURI();
            long now = System.currentTimeMillis();
            Deque<Long> window = hits.computeIfAbsent(key, k -> new ArrayDeque<>());
            boolean blocked;
            synchronized (window) {
                while (!window.isEmpty() && now - window.peekFirst() > WINDOW_MS) window.pollFirst();
                blocked = window.size() >= limit;
                if (!blocked) window.addLast(now);
            }
            if (blocked) {
                res.setStatus(429);
                res.setContentType("application/json");
                res.getWriter().write("{\"message\":\"Too many requests. Please wait a minute and try again.\"}");
                return;
            }
        }
        chain.doFilter(req, res);
    }

    private int limitFor(String method, String path) {
        if (!"POST".equals(method)) return 0;
        return switch (path) {
            case "/api/auth/login", "/api/auth/register", "/api/auth/google",
                 "/api/auth/forgot-password", "/api/auth/reset-password" -> 15;
            case "/api/ai/chat" -> 20;
            default -> 0;
        };
    }
}

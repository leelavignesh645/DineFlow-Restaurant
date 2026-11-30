package com.dineflow.controller;

import com.dineflow.dto.request.ChatRequest;
import com.dineflow.dto.response.ChatResponse;
import com.dineflow.entity.User;
import com.dineflow.service.AiService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiController {
    private final AiService ai;

    /** Open to guests too; the user is null when not logged in, so no order data is ever shared with guests. */
    @PostMapping("/chat")
    public ChatResponse chat(@AuthenticationPrincipal User user, @Valid @RequestBody ChatRequest r) {
        return ai.chat(user, r);
    }
}

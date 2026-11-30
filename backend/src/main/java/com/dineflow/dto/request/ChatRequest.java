package com.dineflow.dto.request;

import jakarta.validation.constraints.*;
import java.util.List;

public record ChatRequest(@NotBlank @Size(max = 1000) String message, List<ChatMessage> history) {}

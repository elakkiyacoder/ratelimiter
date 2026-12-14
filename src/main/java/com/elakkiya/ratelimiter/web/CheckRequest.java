package com.elakkiya.ratelimiter.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CheckRequest (
    @NotBlank @Size(max = 256) String key) {}
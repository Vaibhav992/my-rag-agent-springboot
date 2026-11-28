package com.airesearch.system.web;

import java.time.Instant;

public record SystemInfoResponse(
        String name, String environment, String version, Instant builtAt, Instant serverTime) {}

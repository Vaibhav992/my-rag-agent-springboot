package com.airesearch.system.application;

import java.time.Instant;

public record SystemInfo(
        String applicationName, String environment, String version, Instant builtAt, Instant serverTime) {}

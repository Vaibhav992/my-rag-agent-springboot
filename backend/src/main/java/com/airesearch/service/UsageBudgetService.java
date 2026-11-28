package com.airesearch.service;

import java.math.BigDecimal;
import java.util.UUID;

public interface UsageBudgetService {

    void hold(UUID userId, long tokens, BigDecimal costUsd);

    void adjust(UUID userId, long tokenDifference, BigDecimal costDifferenceUsd);
}

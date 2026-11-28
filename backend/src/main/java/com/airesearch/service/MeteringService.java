package com.airesearch.service;

import com.airesearch.dto.MeteredOperation;
import com.airesearch.dto.TokenUsage;
import com.airesearch.entity.UsageOutcome;

public interface MeteringService {

    void begin(MeteredOperation operation);

    long complete(MeteredOperation operation, TokenUsage actual, UsageOutcome outcome);
}

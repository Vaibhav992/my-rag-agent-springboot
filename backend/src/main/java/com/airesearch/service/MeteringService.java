package com.airesearch.service;

import com.airesearch.dto.BillingDtos.MeteredOperation;
import com.airesearch.dto.BillingDtos.TokenUsage;
import com.airesearch.entity.ProviderUsage;
import com.airesearch.entity.ProviderUsage.UsageOutcome;
import com.airesearch.repository.ProviderUsageRepository;
import java.math.BigDecimal;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MeteringService {

    private final PricingService pricing;
    private final CreditService credits;
    private final UsageBudgetService budgets;
    private final ProviderUsageRepository usageRecords;

    @Transactional
    public void begin(MeteredOperation operation) {
        if (!operation.usesPlatformKey()) {
            return;
        }

        BigDecimal estimatedCost = pricing.providerCostUsd(operation.model(), operation.estimate());
        long estimatedCredits = Math.max(1, pricing.credits(estimatedCost));

        boolean newlyReserved = credits.reserve(operation.userId(), operation.operationId(), estimatedCredits);
        if (newlyReserved) {
            budgets.hold(operation.userId(), operation.estimate().total(), estimatedCost);
        }
    }

    @Transactional
    public long complete(MeteredOperation operation, TokenUsage actual, UsageOutcome outcome) {
        var recorded = usageRecords.findByUserIdAndOperationId(operation.userId(), operation.operationId());
        if (recorded.isPresent()) {
            return recorded.get().getCreditsCharged();
        }

        BigDecimal cost = pricing.providerCostUsd(operation.model(), actual);
        long charged = operation.usesPlatformKey() ? charge(operation, cost, outcome) : 0;

        usageRecords.saveAndFlush(ProviderUsage.builder()
                .userId(operation.userId())
                .operationId(operation.operationId())
                .model(operation.model())
                .keySource(operation.keySource())
                .outcome(outcome)
                .inputTokens(actual.inputTokens())
                .outputTokens(actual.outputTokens())
                .providerCostUsd(cost)
                .creditsCharged(charged)
                .build());

        if (operation.usesPlatformKey()) {
            reconcileBudget(operation, actual, cost);
        }
        return charged;
    }

    private long charge(MeteredOperation operation, BigDecimal cost, UsageOutcome outcome) {
        if (outcome != UsageOutcome.DELIVERED) {
            credits.release(operation.userId(), operation.operationId());
            return 0;
        }
        return credits.settle(operation.userId(), operation.operationId(), pricing.credits(cost));
    }

    private void reconcileBudget(MeteredOperation operation, TokenUsage actual, BigDecimal actualCost) {
        BigDecimal estimatedCost = pricing.providerCostUsd(operation.model(), operation.estimate());

        budgets.adjust(
                operation.userId(),
                actual.total() - operation.estimate().total(),
                actualCost.subtract(estimatedCost));
    }
}

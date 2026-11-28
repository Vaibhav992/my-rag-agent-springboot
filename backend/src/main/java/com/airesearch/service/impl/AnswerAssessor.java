package com.airesearch.service.impl;

import com.airesearch.config.RagProperties;
import com.airesearch.dto.Assessment;
import com.airesearch.dto.TokenUsage;
import com.airesearch.dto.Verdict;
import com.airesearch.entity.AnswerStatus;
import com.airesearch.entity.Citation;
import com.airesearch.service.AnswerVerifier;
import com.airesearch.service.PricingService;
import com.airesearch.service.UsageBudgetService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class AnswerAssessor {

    static final String NO_EVIDENCE_MARKER = "INSUFFICIENT_EVIDENCE";

    private static final Pattern CITATION = Pattern.compile("\\[(\\d{1,3}(?:\\s*,\\s*\\d{1,3})*)]");

    private final AnswerVerifier verifier;
    private final PricingService pricing;
    private final UsageBudgetService budgets;
    private final RagProperties properties;

    public Assessment assess(
            UUID userId, String verifierModel, String question, List<Citation> sources, String answer) {
        if (answer.isBlank() || answer.contains(NO_EVIDENCE_MARKER)) {
            return withheld("The model found no support in the sources");
        }
        Set<Integer> cited = citedNumbers(answer);
        if (cited.isEmpty() || cited.stream().anyMatch(number -> number < 1 || number > sources.size())) {
            return withheld("The answer did not cite its sources correctly");
        }

        Verdict verdict;
        try {
            verdict = verifier.verify(question, sources, answer);
        } catch (RuntimeException exception) {
            log.warn("The answer could not be verified", exception);
            return withheld("The answer could not be verified");
        }
        budgets.adjust(userId, 0, pricing.providerCostUsd(verifierModel, verdict.usage()));

        BigDecimal confidence = BigDecimal.valueOf(verdict.confidence()).setScale(3, RoundingMode.DOWN);
        boolean confident = verdict.confidence() >= properties.verification().threshold();
        List<Citation> used = sources.stream()
                .filter(source -> cited.contains(source.number()))
                .toList();

        return new Assessment(
                confident ? AnswerStatus.DELIVERED : AnswerStatus.WITHHELD,
                confident ? null : "Confidence was below the threshold",
                confident ? used : List.of(),
                confidence,
                verdict.verifier(),
                verdict.usage());
    }

    private Set<Integer> citedNumbers(String answer) {
        Set<Integer> numbers = new LinkedHashSet<>();
        var matcher = CITATION.matcher(answer);

        while (matcher.find()) {
            for (String part : matcher.group(1).split(",")) {
                numbers.add(Integer.parseInt(part.strip()));
            }
        }
        return numbers;
    }

    private Assessment withheld(String reason) {
        return new Assessment(AnswerStatus.WITHHELD, reason, List.of(), null, null, TokenUsage.NONE);
    }
}

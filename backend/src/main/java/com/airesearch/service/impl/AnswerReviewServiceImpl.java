package com.airesearch.service.impl;

import com.airesearch.dto.AiInteractionResponse;
import com.airesearch.dto.PageResponse;
import com.airesearch.entity.AuditAction;
import com.airesearch.entity.ReviewLabel;
import com.airesearch.exception.ApplicationException;
import com.airesearch.exception.ErrorCode;
import com.airesearch.mapper.AiInteractionMapper;
import com.airesearch.repository.AiInteractionRepository;
import com.airesearch.service.AnswerReviewService;
import com.airesearch.service.AuditService;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AnswerReviewServiceImpl implements AnswerReviewService {

    private static final String TARGET = "ai_interaction";

    private final AiInteractionRepository interactionRepository;
    private final AiInteractionMapper mapper;
    private final AuditService audit;

    @Override
    @Transactional
    public PageResponse<AiInteractionResponse> interactions(UUID adminId, int page, int size) {
        var result = interactionRepository.findAll(newestFirst(page, size));

        audit.record(AuditAction.AI_INTERACTIONS_VIEWED, adminId);
        return PageResponse.from(result.map(mapper::toResponse));
    }

    @Override
    @Transactional
    public PageResponse<AiInteractionResponse> queue(UUID adminId, int page, int size) {
        var result = interactionRepository.findAwaitingReview(newestFirst(page, size));

        audit.record(AuditAction.AI_INTERACTIONS_VIEWED, adminId);
        return PageResponse.from(result.map(mapper::toResponse));
    }

    @Override
    @Transactional
    public AiInteractionResponse review(UUID adminId, UUID interactionId, ReviewLabel label) {
        var interaction = interactionRepository.findById(interactionId)
                .orElseThrow(() -> new ApplicationException(ErrorCode.RESOURCE_NOT_FOUND, "Interaction not found"));

        interaction.review(adminId, label);
        audit.record(
                AuditAction.ANSWER_REVIEWED, adminId, TARGET, interactionId, Map.of("label", label.name()));
        return mapper.toResponse(interaction);
    }

    private PageRequest newestFirst(int page, int size) {
        return PageRequest.of(page, size, Sort.by("createdAt").descending());
    }
}

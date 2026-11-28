package com.airesearch.service;

import com.airesearch.dto.AiInteractionResponse;
import com.airesearch.dto.PageResponse;
import com.airesearch.entity.ReviewLabel;
import java.util.UUID;

public interface AnswerReviewService {

    PageResponse<AiInteractionResponse> interactions(UUID adminId, int page, int size);

    PageResponse<AiInteractionResponse> queue(UUID adminId, int page, int size);

    AiInteractionResponse review(UUID adminId, UUID interactionId, ReviewLabel label);
}

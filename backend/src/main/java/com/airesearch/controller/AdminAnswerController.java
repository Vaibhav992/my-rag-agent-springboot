package com.airesearch.controller;

import com.airesearch.dto.AiInteractionResponse;
import com.airesearch.dto.PageResponse;
import com.airesearch.dto.ReviewRequest;
import com.airesearch.security.CurrentUserId;
import com.airesearch.service.AnswerReviewService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
@Tag(name = "Answer review")
@RequiredArgsConstructor
public class AdminAnswerController {

    private final AnswerReviewService answerReviewService;

    @GetMapping("/ai-interactions")
    PageResponse<AiInteractionResponse> interactions(
            @CurrentUserId UUID adminId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return answerReviewService.interactions(adminId, page, size);
    }

    @GetMapping("/reviews")
    PageResponse<AiInteractionResponse> queue(
            @CurrentUserId UUID adminId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return answerReviewService.queue(adminId, page, size);
    }

    @PostMapping("/reviews/{interactionId}")
    AiInteractionResponse review(
            @CurrentUserId UUID adminId,
            @PathVariable UUID interactionId,
            @Valid @RequestBody ReviewRequest request) {
        return answerReviewService.review(adminId, interactionId, request.label());
    }
}

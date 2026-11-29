package com.airesearch.controller;

import com.airesearch.dto.DocumentDtos.Passage;
import com.airesearch.dto.DocumentDtos.SearchRequestBody;
import com.airesearch.security.CurrentUserId;
import com.airesearch.service.RetrievalService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/workspaces/{workspaceId}/search")
@Tag(name = "Search")
@RequiredArgsConstructor
public class SearchController {

    private final RetrievalService retrievalService;

    @PostMapping
    List<Passage> search(
            @CurrentUserId UUID userId,
            @PathVariable UUID workspaceId,
            @Valid @RequestBody SearchRequestBody request) {
        return retrievalService.search(userId, workspaceId, request.documentIds(), request.query());
    }
}

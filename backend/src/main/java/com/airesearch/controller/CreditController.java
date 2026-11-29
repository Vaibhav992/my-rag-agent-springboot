package com.airesearch.controller;

import com.airesearch.dto.BillingDtos.CreditBalanceResponse;
import com.airesearch.dto.BillingDtos.LedgerEntryResponse;
import com.airesearch.dto.PageResponse;
import com.airesearch.security.CurrentUserId;
import com.airesearch.service.CreditService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/credits")
@Tag(name = "Credits")
@RequiredArgsConstructor
public class CreditController {

    private final CreditService creditService;

    @GetMapping
    CreditBalanceResponse balance(@CurrentUserId UUID userId) {
        return creditService.balance(userId);
    }

    @GetMapping("/ledger")
    PageResponse<LedgerEntryResponse> ledger(
            @CurrentUserId UUID userId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return creditService.history(userId, page, size);
    }
}

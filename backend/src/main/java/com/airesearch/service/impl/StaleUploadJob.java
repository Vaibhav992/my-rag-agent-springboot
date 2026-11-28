package com.airesearch.service.impl;

import com.airesearch.service.DocumentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class StaleUploadJob {

    private final DocumentService documents;

    @Scheduled(fixedDelayString = "${app.upload.cleanup-interval}", initialDelayString = "PT1M")
    public void abortStaleUploads() {
        int removed = documents.abortStaleUploads();
        if (removed > 0) {
            log.info("Removed {} abandoned uploads", removed);
        }
    }
}

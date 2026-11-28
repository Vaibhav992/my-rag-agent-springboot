package com.airesearch.service;

import java.util.UUID;

public interface IngestionService {

    void processWindow(UUID documentId, int fromPage);

    void markFailed(UUID documentId);

    void cleanUp(UUID documentId, String storageKey, String uploadId);
}

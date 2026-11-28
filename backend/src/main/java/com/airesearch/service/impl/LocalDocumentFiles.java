package com.airesearch.service.impl;

import com.airesearch.entity.Document;
import com.airesearch.service.ObjectStorage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class LocalDocumentFiles {

    private static final Path DIRECTORY = Path.of(System.getProperty("java.io.tmpdir"), "ai-research-documents");

    private final ObjectStorage storage;

    public Path fetch(Document document) {
        Path target = path(document.getId());
        try {
            if (Files.exists(target) && Files.size(target) == document.getSizeBytes()) {
                return target;
            }
            Files.createDirectories(DIRECTORY);
            Path partial = DIRECTORY.resolve(UUID.randomUUID() + ".part");
            storage.download(document.getStorageKey(), partial);
            return Files.move(partial, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not fetch document " + document.getId(), exception);
        }
    }

    public void evict(UUID documentId) {
        try {
            Files.deleteIfExists(path(documentId));
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not delete the local copy of " + documentId, exception);
        }
    }

    private Path path(UUID documentId) {
        return DIRECTORY.resolve(documentId + ".pdf");
    }
}

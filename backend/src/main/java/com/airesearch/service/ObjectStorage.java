package com.airesearch.service;

import com.airesearch.dto.UploadedPart;
import java.net.URI;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

public interface ObjectStorage {

    String startMultipartUpload(String key, String contentType);

    URI presignPartUpload(String key, String uploadId, int partNumber, Duration lifetime);

    List<UploadedPart> uploadedParts(String key, String uploadId);

    void completeMultipartUpload(String key, String uploadId, List<UploadedPart> parts);

    void abortMultipartUpload(String key, String uploadId);

    long size(String key);

    byte[] readFirstBytes(String key, int length);

    void download(String key, Path target);

    URI presignDownload(String key, String fileName, Duration lifetime);

    void delete(String key);
}

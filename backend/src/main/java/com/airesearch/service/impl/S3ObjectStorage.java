package com.airesearch.service.impl;

import com.airesearch.config.StorageProperties;
import com.airesearch.dto.UploadedPart;
import com.airesearch.service.ObjectStorage;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.sync.ResponseTransformer;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.CompletedPart;
import software.amazon.awssdk.services.s3.model.NoSuchUploadException;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

@Component
@RequiredArgsConstructor
public class S3ObjectStorage implements ObjectStorage {

    private final S3Client client;
    private final S3Presigner presigner;
    private final StorageProperties properties;

    @Override
    public String startMultipartUpload(String key, String contentType) {
        return client.createMultipartUpload(
                request -> request.bucket(properties.bucket()).key(key).contentType(contentType))
                .uploadId();
    }

    @Override
    public URI presignPartUpload(String key, String uploadId, int partNumber, Duration lifetime) {
        var presigned = presigner.presignUploadPart(presign -> presign
                .signatureDuration(lifetime)
                .uploadPartRequest(part -> part
                        .bucket(properties.bucket())
                        .key(key)
                        .uploadId(uploadId)
                        .partNumber(partNumber)));

        return URI.create(presigned.url().toString());
    }

    @Override
    public List<UploadedPart> uploadedParts(String key, String uploadId) {
        return client.listPartsPaginator(request -> request.bucket(properties.bucket()).key(key).uploadId(uploadId))
                .parts()
                .stream()
                .map(part -> new UploadedPart(part.partNumber(), part.size(), part.eTag()))
                .toList();
    }

    @Override
    public void completeMultipartUpload(String key, String uploadId, List<UploadedPart> parts) {
        List<CompletedPart> completed = parts.stream()
                .map(part -> CompletedPart.builder().partNumber(part.partNumber()).eTag(part.etag()).build())
                .toList();

        client.completeMultipartUpload(request -> request
                .bucket(properties.bucket())
                .key(key)
                .uploadId(uploadId)
                .multipartUpload(upload -> upload.parts(completed)));
    }

    @Override
    public void abortMultipartUpload(String key, String uploadId) {
        try {
            client.abortMultipartUpload(
                    request -> request.bucket(properties.bucket()).key(key).uploadId(uploadId));
        } catch (NoSuchUploadException alreadyGone) {
            return;
        }
    }

    @Override
    public long size(String key) {
        return client.headObject(request -> request.bucket(properties.bucket()).key(key))
                .contentLength();
    }

    @Override
    public byte[] readFirstBytes(String key, int length) {
        return client.getObjectAsBytes(
                request -> request.bucket(properties.bucket()).key(key).range("bytes=0-" + (length - 1)))
                .asByteArray();
    }

    @Override
    public void download(String key, Path target) {
        client.getObject(
                request -> request.bucket(properties.bucket()).key(key), ResponseTransformer.toFile(target));
    }

    @Override
    public URI presignDownload(String key, String fileName, Duration lifetime) {
        String disposition = ContentDisposition.attachment()
                .filename(fileName, StandardCharsets.UTF_8)
                .build()
                .toString();

        var presigned = presigner.presignGetObject(presign -> presign
                .signatureDuration(lifetime)
                .getObjectRequest(get -> get
                        .bucket(properties.bucket())
                        .key(key)
                        .responseContentDisposition(disposition)));

        return URI.create(presigned.url().toString());
    }

    @Override
    public void delete(String key) {
        client.deleteObject(request -> request.bucket(properties.bucket()).key(key));
    }
}

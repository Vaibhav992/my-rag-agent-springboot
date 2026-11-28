package com.airesearch.service.impl;

import com.airesearch.exception.ApplicationException;
import com.airesearch.exception.ErrorCode;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.RestClientResponseException;

final class ProviderErrors {

    private static final Logger log = LoggerFactory.getLogger(ProviderErrors.class);

    private ProviderErrors() {}

    static HttpStatus statusOf(Throwable failure) {
        for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
            if (cause instanceof RestClientResponseException response) {
                return HttpStatus.resolve(response.getStatusCode().value());
            }
            String message = String.valueOf(cause.getMessage());
            for (HttpStatus status : List.of(
                    HttpStatus.UNAUTHORIZED, HttpStatus.PAYMENT_REQUIRED, HttpStatus.TOO_MANY_REQUESTS)) {
                if (message.startsWith(String.valueOf(status.value())) || message.contains("HTTP " + status.value())) {
                    return status;
                }
            }
        }
        return null;
    }

    static ApplicationException translate(String provider, HttpStatus status, Exception cause) {
        log.warn("{} call failed with status {}: {}", provider, status, cause.getClass().getSimpleName());

        if (status == HttpStatus.TOO_MANY_REQUESTS || status == HttpStatus.PAYMENT_REQUIRED) {
            return new ApplicationException(ErrorCode.PROVIDER_LIMIT, provider + " limit or balance reached");
        }
        if (status == HttpStatus.UNAUTHORIZED || status == HttpStatus.FORBIDDEN) {
            return new ApplicationException(ErrorCode.PROVIDER_REJECTED, provider + " rejected the API key");
        }
        return new ApplicationException(ErrorCode.PROVIDER_ERROR, provider + " is not available right now");
    }
}

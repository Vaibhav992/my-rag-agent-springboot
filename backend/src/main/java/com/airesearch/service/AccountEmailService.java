package com.airesearch.service;

import com.airesearch.dto.event.EmailRequested;

public interface AccountEmailService {

    void send(EmailRequested request);
}

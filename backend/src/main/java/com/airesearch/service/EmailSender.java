package com.airesearch.service;

public interface EmailSender {

    void send(String recipient, String subject, String body);
}

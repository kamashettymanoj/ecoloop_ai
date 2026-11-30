package com.ecoloop.service;

/**
 * Pluggable email delivery. In dev the console adapter prints the message
 * (no SMTP server in the sandbox); in production the SMTP adapter is used.
 */
public interface EmailSender {

    void send(String to, String subject, String body);
}

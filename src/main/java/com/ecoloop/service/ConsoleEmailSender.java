package com.ecoloop.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

/**
 * Development email adapter: logs the message (and the reset link) to the
 * application log instead of sending it. Clearly marked as DEV-ONLY;
 * SmtpEmailSender takes over on the prod profile.
 */
@Slf4j
@Component
@Primary
public class ConsoleEmailSender implements EmailSender {

    @Override
    public void send(String to, String subject, String body) {
        log.info("[DEV EMAIL] to={} subject={} body={}", to, subject, body);
    }
}

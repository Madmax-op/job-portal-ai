package com.jobportal.auth.notify;

import com.jobportal.auth.domain.AuthUser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class RegistrationEmailService {

    private static final Logger log = LoggerFactory.getLogger(RegistrationEmailService.class);

    private final JavaMailSender mailSender;
    private final String mailHost;
    private final String mailUsername;

    public RegistrationEmailService(
            JavaMailSender mailSender,
            @Value("${spring.mail.host:}") String mailHost,
            @Value("${spring.mail.username:}") String mailUsername
    ) {
        this.mailSender = mailSender;
        this.mailHost = mailHost;
        this.mailUsername = mailUsername;
    }

    /**
     * Sends a best-effort confirmation email. Registration should not fail if SMTP fails.
     */
    public void sendThanksForRegistering(AuthUser user) {
        if (user == null || user.getEmail() == null || user.getEmail().isBlank()) {
            return;
        }
        if (mailHost == null || mailHost.isBlank() || mailUsername == null || mailUsername.isBlank()) {
            log.warn("SMTP not configured (spring.mail.host/username missing). Skipping registration email to {}",
                    user.getEmail());
            return;
        }
        try {
            SimpleMailMessage msg = new SimpleMailMessage();
            msg.setTo(user.getEmail().trim());
            msg.setFrom(mailUsername.trim());
            msg.setSubject("Thanks for registering");
            msg.setText(
                    "Hi " + safe(user.getUsername()) + ",\n\n"
                            + "Thanks for registering on Job Portal.\n\n"
                            + "You can now log in and start using the platform.\n\n"
                            + "Regards,\n"
                            + "Job Portal Team\n"
            );
            mailSender.send(msg);
            log.info("Sent registration email to {}", user.getEmail());
        } catch (Exception e) {
            log.warn("Failed to send registration email to {}", user.getEmail(), e);
        }
    }

    private static String safe(String s) {
        return s == null ? "" : s.trim();
    }
}


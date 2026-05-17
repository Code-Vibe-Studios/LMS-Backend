package com.example.lms.notification.email;

import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@Slf4j
public class EmailService {

    private final JavaMailSender mailSender;
    private final boolean enabled;
    private final String fromAddress;

    public EmailService(
            JavaMailSender mailSender,
            @Value("${lms.email.enabled:true}") boolean enabled,
            @Value("${spring.mail.username:}") String fromAddress) {
        this.mailSender = mailSender;
        this.enabled = enabled;
        this.fromAddress = fromAddress;
    }

    public void sendEmail(String to, String subject, String body) {
        sendEmailSafely(to, subject, body);
    }

    public boolean sendEmailSafely(String to, String subject, String body) {
        if (!shouldSend(to, subject)) {
            return false;
        }

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            if (StringUtils.hasText(fromAddress)) {
                message.setFrom(fromAddress);
            }
            message.setTo(to.trim());
            message.setSubject(subject.trim());
            message.setText(body == null ? "" : body);
            mailSender.send(message);
            log.info("Email sent successfully to={} subject={}", to, subject);
            return true;
        } catch (Exception exception) {
            log.error("Failed to send email to={} subject={}", to, subject, exception);
            return false;
        }
    }

    public void sendHtmlEmail(String to, String subject, String htmlBody) {
        sendHtmlEmailSafely(to, subject, htmlBody);
    }

    public boolean sendHtmlEmailSafely(String to, String subject, String htmlBody) {
        if (!shouldSend(to, subject)) {
            return false;
        }

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            if (StringUtils.hasText(fromAddress)) {
                helper.setFrom(fromAddress);
            }
            helper.setTo(to.trim());
            helper.setSubject(subject.trim());
            helper.setText(htmlBody == null ? "" : htmlBody, true);
            mailSender.send(message);
            log.info("HTML email sent successfully to={} subject={}", to, subject);
            return true;
        } catch (Exception exception) {
            log.error("Failed to send HTML email to={} subject={}", to, subject, exception);
            return false;
        }
    }

    private boolean shouldSend(String to, String subject) {
        if (!enabled) {
            log.debug("Email sending is disabled. Skipping subject={}", subject);
            return false;
        }
        if (!StringUtils.hasText(to)) {
            log.warn("Skipping email because recipient address is missing subject={}", subject);
            return false;
        }
        if (!StringUtils.hasText(subject)) {
            log.warn("Skipping email to={} because subject is missing", to);
            return false;
        }
        return true;
    }
}

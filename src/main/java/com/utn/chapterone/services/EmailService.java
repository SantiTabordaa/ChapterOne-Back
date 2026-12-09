package com.utn.chapterone.services;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final boolean mailEnabled;
    private final String fromAddress;
    private final String fromName;

    @Autowired
    public EmailService(
            ObjectProvider<JavaMailSender> mailSenderProvider,
            @Value("${app.mail.enabled:false}") boolean mailEnabled,
            @Value("${app.mail.from:no-reply@chapterone.local}") String fromAddress,
            @Value("${app.mail.from-name:Chapter One}") String fromName
    ) {
        this.mailSenderProvider = mailSenderProvider;
        this.mailEnabled = mailEnabled;
        this.fromAddress = fromAddress;
        this.fromName = fromName;
    }

    EmailService(
            ObjectProvider<JavaMailSender> mailSenderProvider,
            boolean mailEnabled,
            String fromAddress
    ) {
        this(mailSenderProvider, mailEnabled, fromAddress, "Chapter One");
    }

    @Async
    public void sendEmail(String to, String subject, String body) {
        if (to == null || to.isBlank()) {
            log.warn("Se intentó enviar un email sin destinatario (asunto='{}').", subject);
            return;
        }

        if (!mailEnabled) {
            logLocalEmail(to, subject, body);
            return;
        }

        JavaMailSender mailSender = resolveMailSender(to);
        if (mailSender == null) {
            return;
        }

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromAddress);
            message.setTo(to);
            message.setSubject(subject);
            message.setText(body);
            mailSender.send(message);
            log.info("Email enviado correctamente a {} (asunto='{}').", to, subject);
        } catch (MailException ex) {
            log.error("Error SMTP al enviar email a {} (asunto='{}'): {}", to, subject, ex.getMessage(), ex);
        } catch (RuntimeException ex) {
            log.error("Error inesperado al enviar email a {} (asunto='{}'): {}", to, subject, ex.getMessage(), ex);
        }
    }

    @Async
    public void sendHtmlEmail(String to, String subject, String plainTextBody, String htmlBody) {
        if (to == null || to.isBlank()) {
            log.warn("Se intentó enviar un email HTML sin destinatario (asunto='{}').", subject);
            return;
        }

        if (!mailEnabled) {
            logLocalEmail(to, subject, plainTextBody);
            return;
        }

        JavaMailSender mailSender = resolveMailSender(to);
        if (mailSender == null) {
            return;
        }

        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, StandardCharsets.UTF_8.name());
            if (fromName != null && !fromName.isBlank()) {
                helper.setFrom(fromAddress, fromName);
            } else {
                helper.setFrom(fromAddress);
            }
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(plainTextBody, htmlBody);

            mailSender.send(mimeMessage);
            log.info("Email HTML enviado correctamente a {} (asunto='{}').", to, subject);
        } catch (MailException | MessagingException | UnsupportedEncodingException ex) {
            log.error("Error al enviar email HTML a {} (asunto='{}'): {}", to, subject, ex.getMessage(), ex);
        } catch (RuntimeException ex) {
            log.error("Error inesperado al enviar email HTML a {} (asunto='{}'): {}", to, subject, ex.getMessage(), ex);
        }
    }

    private JavaMailSender resolveMailSender(String to) {
        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
        if (mailSender == null) {
            log.error(
                    "MAIL_ENABLED=true pero no hay JavaMailSender configurado (verificá MAIL_HOST en .env). Destinatario: {}",
                    to
            );
        }
        return mailSender;
    }

    private void logLocalEmail(String to, String subject, String body) {
        log.info(
                "[MAIL DESHABILITADO - modo local]\nPara: {}\nAsunto: {}\n---\n{}\n---",
                to,
                subject,
                body
        );
    }
}

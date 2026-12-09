package com.utn.chapterone.services;

import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmailServiceTest {

    @Mock
    private ObjectProvider<JavaMailSender> mailSenderProvider;

    @Mock
    private JavaMailSender mailSender;

    @Test
    void sendEmail_whenDisabled_doesNotCallJavaMailSender() {
        EmailService service = new EmailService(mailSenderProvider, false, "no-reply@chapterone.local");

        service.sendEmail("lector@ejemplo.com", "Asunto", "Contenido");

        verify(mailSenderProvider, never()).getIfAvailable();
        verify(mailSender, never()).send(any(SimpleMailMessage.class));
    }

    @Test
    void sendEmail_whenEnabled_sendsSimpleMailMessage() {
        when(mailSenderProvider.getIfAvailable()).thenReturn(mailSender);
        EmailService service = new EmailService(mailSenderProvider, true, "no-reply@chapterone.com");

        service.sendEmail("lector@ejemplo.com", "Recuperar clave", "Hola, entrá acá.");

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());

        SimpleMailMessage sent = captor.getValue();
        assertEquals("no-reply@chapterone.com", sent.getFrom());
        assertArrayEquals(new String[]{"lector@ejemplo.com"}, sent.getTo());
        assertEquals("Recuperar clave", sent.getSubject());
        assertEquals("Hola, entrá acá.", sent.getText());
    }

    @Test
    void sendEmail_whenSmtpFails_swallowsAndLogsWithoutThrowing() {
        when(mailSenderProvider.getIfAvailable()).thenReturn(mailSender);
        doThrow(new MailSendException("SMTP caído")).when(mailSender).send(any(SimpleMailMessage.class));
        EmailService service = new EmailService(mailSenderProvider, true, "no-reply@chapterone.com");

        assertDoesNotThrow(() -> service.sendEmail("lector@ejemplo.com", "Asunto", "Cuerpo"));
    }

    @Test
    void sendEmail_whenMailSenderBeanMissing_doesNotThrow() {
        when(mailSenderProvider.getIfAvailable()).thenReturn(null);
        EmailService service = new EmailService(mailSenderProvider, true, "no-reply@chapterone.com");

        assertDoesNotThrow(() -> service.sendEmail("lector@ejemplo.com", "Asunto", "Cuerpo"));
    }

    @Test
    void sendHtmlEmail_whenDisabled_doesNotCallJavaMailSender() {
        EmailService service = new EmailService(mailSenderProvider, false, "no-reply@chapterone.local", "Chapter One");

        service.sendHtmlEmail("lector@ejemplo.com", "Asunto", "Texto", "<p>HTML</p>");

        verify(mailSenderProvider, never()).getIfAvailable();
        verify(mailSender, never()).send(any(MimeMessage.class));
    }

    @Test
    void sendHtmlEmail_whenEnabled_sendsMultipartMimeMessage() throws Exception {
        MimeMessage mimeMessage = new MimeMessage(Session.getInstance(new Properties()));
        when(mailSenderProvider.getIfAvailable()).thenReturn(mailSender);
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
        EmailService service = new EmailService(mailSenderProvider, true, "no-reply@chapterone.com", "Chapter One");

        service.sendHtmlEmail("lector@ejemplo.com", "Restablecé tu contraseña", "Texto plano", "<h1>Hola</h1>");

        verify(mailSender).send(mimeMessage);
        assertEquals("Restablecé tu contraseña", mimeMessage.getSubject());
        assertEquals("Chapter One <no-reply@chapterone.com>", mimeMessage.getFrom()[0].toString());
    }

    @Test
    void sendHtmlEmail_whenSmtpFails_swallowsWithoutThrowing() {
        MimeMessage mimeMessage = new MimeMessage(Session.getInstance(new Properties()));
        when(mailSenderProvider.getIfAvailable()).thenReturn(mailSender);
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
        doThrow(new MailSendException("SMTP error")).when(mailSender).send(any(MimeMessage.class));
        EmailService service = new EmailService(mailSenderProvider, true, "no-reply@chapterone.com", "Chapter One");

        assertDoesNotThrow(() -> service.sendHtmlEmail("lector@ejemplo.com", "Asunto", "Texto", "<p>HTML</p>"));
    }
}

package com.utn.chapterone.services;

import com.utn.chapterone.entities.PasswordResetToken;
import com.utn.chapterone.entities.Usuario;
import com.utn.chapterone.exceptions.BadRequestException;
import com.utn.chapterone.repositories.PasswordResetTokenRepository;
import com.utn.chapterone.repositories.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PasswordResetServiceTest {

    private static final Clock FIXED_CLOCK = Clock.fixed(Instant.parse("2026-12-09T13:00:00Z"), ZoneOffset.UTC);
    private static final LocalDateTime NOW = LocalDateTime.now(FIXED_CLOCK);

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private PasswordResetTokenRepository tokenRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private EmailService emailService;

    private PasswordResetService service;

    @BeforeEach
    void setUp() {
        service = new PasswordResetService(
                usuarioRepository,
                tokenRepository,
                passwordEncoder,
                emailService,
                "http://localhost:5173/",
                30,
                FIXED_CLOCK
        );
    }

    @Test
    void requestPasswordReset_unknownEmail_doesNothingSilently() {
        when(usuarioRepository.findByEmailIgnoreCase("inexistente@ejemplo.com")).thenReturn(Optional.empty());

        service.requestPasswordReset("  inexistente@ejemplo.com ");

        verify(tokenRepository, never()).save(any());
        verify(emailService, never()).sendHtmlEmail(anyString(), anyString(), anyString(), anyString());
    }

    @Test
    void requestPasswordReset_existingUser_invalidatesPreviousTokensHashesNewOneAndSendsEmail() {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(10);
        usuario.setNombre("Nacho");
        usuario.setUsername("nacho");
        usuario.setEmail("nacho@ejemplo.com");

        PasswordResetToken previousToken = new PasswordResetToken("old-hash", usuario, NOW.plusMinutes(20), NOW.minusMinutes(10));

        when(usuarioRepository.findByEmailIgnoreCase("NACHO@ejemplo.com")).thenReturn(Optional.of(usuario));
        when(tokenRepository.findByUsuarioAndUsedAtIsNull(usuario)).thenReturn(List.of(previousToken));

        service.requestPasswordReset("NACHO@ejemplo.com");

        assertNotNull(previousToken.getUsedAt());
        verify(tokenRepository).saveAll(List.of(previousToken));

        ArgumentCaptor<PasswordResetToken> tokenCaptor = ArgumentCaptor.forClass(PasswordResetToken.class);
        verify(tokenRepository).save(tokenCaptor.capture());
        PasswordResetToken savedToken = tokenCaptor.getValue();

        assertEquals(NOW.plusMinutes(30), savedToken.getExpiresAt());
        assertEquals(64, savedToken.getTokenHash().length());

        ArgumentCaptor<String> textCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> htmlCaptor = ArgumentCaptor.forClass(String.class);
        verify(emailService).sendHtmlEmail(
                eq("nacho@ejemplo.com"),
                eq("Restablecé tu contraseña — Chapter One"),
                textCaptor.capture(),
                htmlCaptor.capture()
        );

        String body = textCaptor.getValue();
        String html = htmlCaptor.getValue();
        String prefix = "http://localhost:5173/reset-password?token=";
        assertTrue(body.contains(prefix));
        assertTrue(html.contains(prefix));
        assertTrue(html.contains("Chapter One"));
        assertTrue(html.contains("Restablecer contraseña"));

        String rawToken = body.substring(body.indexOf(prefix) + prefix.length()).split("\\s+")[0];
        assertFalse(rawToken.isBlank());
        assertNotEquals(rawToken, savedToken.getTokenHash());
        assertEquals(PasswordResetService.sha256Hex(rawToken), savedToken.getTokenHash());
    }

    @Test
    void passwordResetTemplate_escapesHtmlInDisplayName() {
        EmailTemplates.EmailContent email = EmailTemplates.buildPasswordResetEmail(
                "<script>alert('x')</script>",
                "http://localhost:5173/reset-password?token=abc",
                30
        );

        assertFalse(email.html().contains("<script>"));
        assertTrue(email.html().contains("&lt;script&gt;"));
    }

    @Test
    void resetPassword_validToken_updatesEncodedPasswordAndMarksTokenUsed() {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(10);
        usuario.setPassword("old-hash");

        String rawToken = "valid-raw-token";
        String tokenHash = PasswordResetService.sha256Hex(rawToken);
        PasswordResetToken resetToken = new PasswordResetToken(tokenHash, usuario, NOW.plusMinutes(15), NOW.minusMinutes(15));

        when(tokenRepository.findByTokenHash(tokenHash)).thenReturn(Optional.of(resetToken));
        when(passwordEncoder.encode("NuevaClave1")).thenReturn("encoded-nueva-clave");

        service.resetPassword(rawToken, "NuevaClave1");

        assertEquals("encoded-nueva-clave", usuario.getPassword());
        assertEquals(NOW, resetToken.getUsedAt());
        verify(usuarioRepository).save(usuario);
        verify(tokenRepository).save(resetToken);
    }

    @Test
    void resetPassword_weakPassword_throwsBadRequestWithoutQueryingRepository() {
        assertThrows(BadRequestException.class, () -> service.resetPassword("any-token", "debil123"));
        verify(tokenRepository, never()).findByTokenHash(anyString());
    }

    @Test
    void resetPassword_unknownToken_throwsBadRequest() {
        String tokenHash = PasswordResetService.sha256Hex("no-existe");
        when(tokenRepository.findByTokenHash(tokenHash)).thenReturn(Optional.empty());

        assertThrows(BadRequestException.class, () -> service.resetPassword("no-existe", "NuevaClave1"));
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void resetPassword_alreadyUsedToken_throwsBadRequest() {
        Usuario usuario = new Usuario();
        String rawToken = "used-token";
        String tokenHash = PasswordResetService.sha256Hex(rawToken);
        PasswordResetToken usedToken = new PasswordResetToken(tokenHash, usuario, NOW.plusMinutes(15), NOW.minusMinutes(15));
        usedToken.setUsedAt(NOW.minusMinutes(1));

        when(tokenRepository.findByTokenHash(tokenHash)).thenReturn(Optional.of(usedToken));

        assertThrows(BadRequestException.class, () -> service.resetPassword(rawToken, "NuevaClave1"));
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void resetPassword_expiredToken_throwsBadRequest() {
        Usuario usuario = new Usuario();
        String rawToken = "expired-token";
        String tokenHash = PasswordResetService.sha256Hex(rawToken);
        PasswordResetToken expiredToken = new PasswordResetToken(tokenHash, usuario, NOW.minusSeconds(1), NOW.minusMinutes(31));

        when(tokenRepository.findByTokenHash(tokenHash)).thenReturn(Optional.of(expiredToken));

        assertThrows(BadRequestException.class, () -> service.resetPassword(rawToken, "NuevaClave1"));
        verify(usuarioRepository, never()).save(any());
    }
}

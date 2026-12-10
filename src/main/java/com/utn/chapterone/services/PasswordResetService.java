package com.utn.chapterone.services;

import com.utn.chapterone.entities.PasswordResetToken;
import com.utn.chapterone.entities.Usuario;
import com.utn.chapterone.exceptions.BadRequestException;
import com.utn.chapterone.repositories.PasswordResetTokenRepository;
import com.utn.chapterone.repositories.UsuarioRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;

@Service
public class PasswordResetService {

    public static final String PASSWORD_POLICY_REGEX = "^(?=.*[a-z])(?=.*[A-Z]).{8,}$";
    private static final int TOKEN_BYTE_LENGTH = 32;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final UsuarioRepository usuarioRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;
    private final String frontendUrl;
    private final long expirationMinutes;
    private final Clock clock;

    @Autowired
    public PasswordResetService(
            UsuarioRepository usuarioRepository,
            PasswordResetTokenRepository tokenRepository,
            PasswordEncoder passwordEncoder,
            EmailService emailService,
            @Value("${app.frontend-url:http://localhost:5173}") String frontendUrl,
            @Value("${app.password-reset.expiration-minutes:30}") long expirationMinutes
    ) {
        this(usuarioRepository, tokenRepository, passwordEncoder, emailService, frontendUrl, expirationMinutes, Clock.systemDefaultZone());
    }

    PasswordResetService(
            UsuarioRepository usuarioRepository,
            PasswordResetTokenRepository tokenRepository,
            PasswordEncoder passwordEncoder,
            EmailService emailService,
            String frontendUrl,
            long expirationMinutes,
            Clock clock
    ) {
        this.usuarioRepository = usuarioRepository;
        this.tokenRepository = tokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
        this.frontendUrl = frontendUrl;
        this.expirationMinutes = expirationMinutes;
        this.clock = clock;
    }

    @Transactional
    public void requestPasswordReset(String rawEmail) {
        if (rawEmail == null || rawEmail.isBlank()) {
            return;
        }

        Optional<Usuario> usuarioOpt = usuarioRepository.findByEmailIgnoreCase(rawEmail.trim());
        if (usuarioOpt.isEmpty()) {
            // Anti-enumeración: no revelar si el correo existe o no.
            return;
        }

        Usuario usuario = usuarioOpt.get();
        LocalDateTime now = LocalDateTime.now(clock);

        // Invalidar tokens activos previos del mismo usuario
        List<PasswordResetToken> activeTokens = tokenRepository.findByUsuarioAndUsedAtIsNull(usuario);
        if (!activeTokens.isEmpty()) {
            for (PasswordResetToken existing : activeTokens) {
                existing.setUsedAt(now);
            }
            tokenRepository.saveAll(activeTokens);
        }

        String rawToken = generateRawToken();
        String tokenHash = sha256Hex(rawToken);

        PasswordResetToken resetToken = new PasswordResetToken(
                tokenHash,
                usuario,
                now.plusMinutes(expirationMinutes),
                now
        );
        tokenRepository.save(resetToken);

        String resetUrl = buildResetUrl(rawToken);
        String displayName = (usuario.getNombre() != null && !usuario.getNombre().isBlank())
                ? usuario.getNombre()
                : usuario.getUsername();

        EmailTemplates.EmailContent email = EmailTemplates.buildPasswordResetEmail(
                displayName,
                resetUrl,
                expirationMinutes
        );

        emailService.sendHtmlEmail(usuario.getEmail(), email.subject(), email.plainText(), email.html());
    }

    @Transactional
    public void resetPassword(String rawToken, String newPassword) {
        if (newPassword == null || !newPassword.matches(PASSWORD_POLICY_REGEX)) {
            throw new BadRequestException(
                    "La contraseña debe tener al menos 8 caracteres, incluyendo una letra mayúscula y una minúscula."
            );
        }

        if (rawToken == null || rawToken.isBlank()) {
            throw new BadRequestException("El enlace de recuperación es inválido o ha expirado.");
        }

        LocalDateTime now = LocalDateTime.now(clock);
        String tokenHash = sha256Hex(rawToken.trim());

        PasswordResetToken resetToken = tokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new BadRequestException("El enlace de recuperación es inválido o ha expirado."));

        if (resetToken.isUsed() || resetToken.isExpired(now)) {
            throw new BadRequestException("El enlace de recuperación es inválido o ha expirado.");
        }

        Usuario usuario = resetToken.getUsuario();
        usuario.setPassword(passwordEncoder.encode(newPassword));
        usuarioRepository.save(usuario);

        resetToken.setUsedAt(now);
        tokenRepository.save(resetToken);
    }

    static String sha256Hex(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashed);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Algoritmo SHA-256 no disponible", e);
        }
    }

    private String generateRawToken() {
        byte[] bytes = new byte[TOKEN_BYTE_LENGTH];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String buildResetUrl(String rawToken) {
        String base = frontendUrl == null ? "http://localhost:5173" : frontendUrl.replaceAll("/+$", "");
        return base + "/reset-password?token=" + rawToken;
    }
}

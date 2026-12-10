package com.utn.chapterone.services;

import com.utn.chapterone.entities.Club;
import com.utn.chapterone.entities.PosteoClub;
import com.utn.chapterone.entities.Solicitud;
import com.utn.chapterone.entities.Usuario;
import com.utn.chapterone.repositories.SolicitudRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class ClubNotificationService {

    private record Recipient(String email, String displayName) {
    }

    private final SolicitudRepository solicitudRepository;
    private final EmailService emailService;
    private final String frontendUrl;

    @Autowired
    public ClubNotificationService(
            SolicitudRepository solicitudRepository,
            EmailService emailService,
            @Value("${app.frontend-url:http://localhost:5173}") String frontendUrl
    ) {
        this.solicitudRepository = solicitudRepository;
        this.emailService = emailService;
        this.frontendUrl = normalizeBaseUrl(frontendUrl);
    }

    public void notificarNuevoPosteo(Club club, Usuario autor, PosteoClub posteo) {
        if (club == null || club.getIdClub() == null || posteo == null) {
            return;
        }

        Integer autorId = autor != null ? autor.getIdUsuario() : null;
        List<Recipient> recipients = collectRecipients(club, autorId);
        if (recipients.isEmpty()) {
            return;
        }

        String clubName = club.getNombreClub();
        String authorDisplayName = formatDisplayName(autor);
        String authorUsername = autor != null ? autor.getUsername() : null;
        String postContent = posteo.getContenido();
        String clubUrl = frontendUrl + "/clubes/" + club.getIdClub();

        Runnable dispatchTask = () -> {
            for (Recipient recipient : recipients) {
                EmailTemplates.EmailContent email = EmailTemplates.buildNewClubPostEmail(
                        recipient.displayName(),
                        clubName,
                        authorDisplayName,
                        authorUsername,
                        postContent,
                        clubUrl
                );
                emailService.sendHtmlEmail(
                        recipient.email(),
                        email.subject(),
                        email.plainText(),
                        email.html()
                );
            }
        };

        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    dispatchTask.run();
                }
            });
        } else {
            dispatchTask.run();
        }
    }

    private List<Recipient> collectRecipients(Club club, Integer autorId) {
        Map<Integer, Recipient> recipientsById = new LinkedHashMap<>();

        Usuario admin = club.getAdmin();
        Integer adminId = admin != null ? admin.getIdUsuario() : null;
        addCandidate(recipientsById, admin, autorId);

        List<Solicitud> solicitudesAceptadas = solicitudRepository
                .findMiembrosAceptadosPorClubExcluyendoAdmin(club.getIdClub(), adminId);
        if (solicitudesAceptadas != null) {
            for (Solicitud solicitud : solicitudesAceptadas) {
                if (solicitud != null) {
                    addCandidate(recipientsById, solicitud.getUsuario(), autorId);
                }
            }
        }

        return new ArrayList<>(recipientsById.values());
    }

    private void addCandidate(Map<Integer, Recipient> target, Usuario usuario, Integer autorId) {
        if (usuario == null || usuario.getIdUsuario() == null) {
            return;
        }
        if (Objects.equals(usuario.getIdUsuario(), autorId)) {
            return;
        }
        String email = usuario.getEmail();
        if (email == null || email.isBlank()) {
            return;
        }
        target.putIfAbsent(usuario.getIdUsuario(), new Recipient(email.trim(), formatDisplayName(usuario)));
    }

    private String formatDisplayName(Usuario usuario) {
        if (usuario == null) {
            return "lector";
        }
        String nombre = usuario.getNombre() != null ? usuario.getNombre().trim() : "";
        String apellido = usuario.getApellido() != null ? usuario.getApellido().trim() : "";
        String fullName = (nombre + " " + apellido).trim();
        if (!fullName.isBlank()) {
            return fullName;
        }
        if (usuario.getUsername() != null && !usuario.getUsername().isBlank()) {
            return usuario.getUsername().trim();
        }
        return "lector";
    }

    private static String normalizeBaseUrl(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) {
            return "http://localhost:5173";
        }
        String trimmed = rawUrl.trim();
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed;
    }
}

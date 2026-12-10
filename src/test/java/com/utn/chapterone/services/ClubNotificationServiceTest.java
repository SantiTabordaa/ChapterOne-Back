package com.utn.chapterone.services;

import com.utn.chapterone.entities.Club;
import com.utn.chapterone.entities.PosteoClub;
import com.utn.chapterone.entities.Solicitud;
import com.utn.chapterone.entities.Usuario;
import com.utn.chapterone.repositories.SolicitudRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ClubNotificationServiceTest {

    @Mock
    private SolicitudRepository solicitudRepository;
    @Mock
    private EmailService emailService;

    private ClubNotificationService service;

    @BeforeEach
    void setUp() {
        service = new ClubNotificationService(solicitudRepository, emailService, "http://localhost:5173/");
    }

    private Usuario buildUser(Integer id, String nombre, String apellido, String username, String email) {
        Usuario u = new Usuario();
        u.setIdUsuario(id);
        u.setNombre(nombre);
        u.setApellido(apellido);
        u.setUsername(username);
        u.setEmail(email);
        return u;
    }

    private Solicitud acceptedMembership(Usuario usuario, Club club) {
        Solicitud s = new Solicitud();
        s.setUsuario(usuario);
        s.setClub(club);
        s.setEstado("Aceptado");
        return s;
    }

    @Test
    void notificarNuevoPosteo_notifiesClubAdminAndAcceptedMembersExcludingAuthor() {
        Usuario adminClub = buildUser(1, "Santi", "Taborda", "santi", "santi@example.com");
        Usuario autor = buildUser(2, "Nacho", "Taborda", "nacho", "nacho@example.com");
        Usuario otroMiembro = buildUser(3, "Lucía", "Gómez", "lucia", "lucia@example.com");
        Usuario sinEmail = buildUser(4, "Sin", "Mail", "sinmail", "   ");

        Club club = new Club();
        club.setIdClub(10);
        club.setNombreClub("Club Fantasía");
        club.setAdmin(adminClub);

        PosteoClub posteo = new PosteoClub();
        posteo.setIdPosteo(55);
        posteo.setClub(club);
        posteo.setUsuario(autor);
        posteo.setContenido("¿Qué les pareció el <capítulo 4>?");

        when(solicitudRepository.findMiembrosAceptadosPorClubExcluyendoAdmin(10, 1))
                .thenReturn(List.of(
                        acceptedMembership(autor, club),
                        acceptedMembership(otroMiembro, club),
                        acceptedMembership(otroMiembro, club), // duplicada: no debe enviar dos veces
                        acceptedMembership(sinEmail, club)
                ));

        service.notificarNuevoPosteo(club, autor, posteo);

        ArgumentCaptor<String> subjectCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> textCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> htmlCaptor = ArgumentCaptor.forClass(String.class);

        verify(emailService, times(1)).sendHtmlEmail(
                eq("santi@example.com"),
                subjectCaptor.capture(),
                textCaptor.capture(),
                htmlCaptor.capture()
        );
        verify(emailService, times(1)).sendHtmlEmail(
                eq("lucia@example.com"),
                anyString(),
                anyString(),
                anyString()
        );
        verify(emailService, never()).sendHtmlEmail(eq("nacho@example.com"), anyString(), anyString(), anyString());
        verifyNoMoreInteractions(emailService);

        assertEquals("Nuevo posteo en Club Fantasía — Chapter One", subjectCaptor.getValue());
        assertTrue(textCaptor.getValue().contains("http://localhost:5173/clubes/10"));
        assertTrue(textCaptor.getValue().contains("Nacho Taborda"));
        assertTrue(htmlCaptor.getValue().contains("http://localhost:5173/clubes/10"));
        assertTrue(htmlCaptor.getValue().contains("&lt;capítulo 4&gt;"));
        assertFalse(htmlCaptor.getValue().contains("<capítulo 4>"));
    }

    @Test
    void notificarNuevoPosteo_whenAuthorIsClubAdminAndOnlyMember_sendsNoEmails() {
        Usuario adminClub = buildUser(1, "Santi", "Taborda", "santi", "santi@example.com");
        Club club = new Club();
        club.setIdClub(12);
        club.setNombreClub("Club Solo");
        club.setAdmin(adminClub);

        PosteoClub posteo = new PosteoClub();
        posteo.setIdPosteo(1);
        posteo.setClub(club);
        posteo.setUsuario(adminClub);
        posteo.setContenido("Bienvenidos al club");

        when(solicitudRepository.findMiembrosAceptadosPorClubExcluyendoAdmin(12, 1))
                .thenReturn(List.of());

        service.notificarNuevoPosteo(club, adminClub, posteo);

        verifyNoInteractions(emailService);
    }
}

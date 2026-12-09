package com.utn.chapterone.services;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.utn.chapterone.dto.club.MiembroClubDTO;
import com.utn.chapterone.entities.Club;
import com.utn.chapterone.entities.Solicitud;
import com.utn.chapterone.entities.Usuario;
import com.utn.chapterone.repositories.ClubRepository;
import com.utn.chapterone.repositories.SolicitudRepository;
import com.utn.chapterone.repositories.UsuarioRepository;
import com.utn.chapterone.security.AuthorizationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.sql.Date;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ClubServiceTest {

    @Mock private ClubRepository clubRepository;
    @Mock private SolicitudRepository solicitudRepository;
    @Mock private UsuarioRepository usuarioRepository;
    @Mock private AuthorizationService authz;

    @InjectMocks
    private ClubService clubService;

    private Usuario administradorClub;
    private Usuario miembro;
    private Club club;

    @BeforeEach
    void setUp() {
        administradorClub = new Usuario();
        administradorClub.setIdUsuario(1);
        administradorClub.setNombre("Ana");
        administradorClub.setApellido("Admin");
        administradorClub.setUsername("ana.admin");
        administradorClub.setEmail("ana@example.com");

        miembro = new Usuario();
        miembro.setIdUsuario(2);
        miembro.setNombre("Bruno");
        miembro.setApellido("Lector");
        miembro.setUsername("bruno.reader");
        miembro.setEmail("bruno@example.com");
        miembro.setUrlFotoPerfil("/uploads/bruno.png");

        club = new Club();
        club.setIdClub(20);
        club.setNombreClub("Club Misterio");
        club.setAdmin(administradorClub);
        club.setPrivado(true);
    }

    @Test
    void obtenerMiembrosIncluyeAdministradorDeClubPrimeroYLuegoAceptadosSinExponerEmail() throws Exception {
        Date fechaUnion = Date.valueOf(LocalDate.of(2026, 4, 5));
        Solicitud aceptada = new Solicitud();
        aceptada.setIdSolicitud(10);
        aceptada.setUsuario(miembro);
        aceptada.setClub(club);
        aceptada.setEstado("Aceptado");
        aceptada.setRol(null);
        aceptada.setFechaUnion(fechaUnion);

        when(clubRepository.findById(20)).thenReturn(Optional.of(club));
        when(solicitudRepository.findAceptadasPorClub(20)).thenReturn(List.of(aceptada));

        List<MiembroClubDTO> miembros = clubService.obtenerMiembros(20);

        assertEquals(2, miembros.size());

        MiembroClubDTO primero = miembros.get(0);
        assertEquals(1, primero.getIdUsuario());
        assertTrue(primero.isEsAdministradorClub());
        assertEquals(ClubService.ROL_ADMINISTRADOR_CLUB, primero.getRol());
        assertNull(primero.getFechaUnion());

        MiembroClubDTO segundo = miembros.get(1);
        assertEquals(2, segundo.getIdUsuario());
        assertFalse(segundo.isEsAdministradorClub());
        assertEquals("miembro", segundo.getRol());
        assertEquals(fechaUnion, segundo.getFechaUnion());

        String json = new ObjectMapper().writeValueAsString(miembros);
        assertFalse(json.contains("email"), "No debe exponer el campo email");
        assertFalse(json.contains("ana@example.com"));
        assertFalse(json.contains("bruno@example.com"));
    }

    @Test
    void obtenerMiembrosEvitaDuplicarAlAdministradorDeClubSiTieneSolicitudAceptada() {
        Solicitud solicitudAdministradorClub = new Solicitud();
        solicitudAdministradorClub.setIdSolicitud(11);
        solicitudAdministradorClub.setUsuario(administradorClub);
        solicitudAdministradorClub.setClub(club);
        solicitudAdministradorClub.setEstado("Aceptado");
        solicitudAdministradorClub.setRol("miembro");

        when(clubRepository.findById(20)).thenReturn(Optional.of(club));
        when(solicitudRepository.findAceptadasPorClub(20)).thenReturn(List.of(solicitudAdministradorClub));

        List<MiembroClubDTO> miembros = clubService.obtenerMiembros(20);

        assertEquals(1, miembros.size());
        assertTrue(miembros.get(0).isEsAdministradorClub());
    }

    @Test
    void obtenerMiembrosLanza404SiClubNoExiste() {
        when(clubRepository.findById(999)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> clubService.obtenerMiembros(999)
        );
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
        verify(solicitudRepository, never()).findAceptadasPorClub(any());
    }
}

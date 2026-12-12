package com.utn.chapterone.services;

import com.utn.chapterone.dto.club.HistorialClubDTO;
import com.utn.chapterone.dto.club.HistorialClubInputDTO;
import com.utn.chapterone.entities.Club;
import com.utn.chapterone.entities.HistorialClub;
import com.utn.chapterone.entities.Libro;
import com.utn.chapterone.exceptions.BadRequestException;
import com.utn.chapterone.exceptions.ConflictException;
import com.utn.chapterone.repositories.ClubRepository;
import com.utn.chapterone.repositories.HistorialClubRepository;
import com.utn.chapterone.repositories.LibroRepository;
import com.utn.chapterone.security.AuthorizationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class HistorialClubServiceTest {

    @Mock private HistorialClubRepository historialRepo;
    @Mock private ClubRepository clubRepo;
    @Mock private LibroRepository libroRepo;
    @Mock private AuthorizationService authz;

    @InjectMocks
    private HistorialClubService service;

    private Club clubPublico;
    private Club clubPrivado;
    private Libro libro;

    @BeforeEach
    void setUp() {
        clubPublico = new Club();
        clubPublico.setIdClub(1);
        clubPublico.setNombreClub("Club Público");
        clubPublico.setPrivado(false);

        clubPrivado = new Club();
        clubPrivado.setIdClub(2);
        clubPrivado.setNombreClub("Club Privado");
        clubPrivado.setPrivado(true);

        libro = new Libro();
        libro.setIdLibro(10);
        libro.setTitulo("Dune");
    }

    @Test
    void obtenerPorClubRespetaVisibilidadPublicoVsPrivado() {
        HistorialClub hPublico = new HistorialClub(clubPublico, libro, "2026-12");
        when(clubRepo.findById(1)).thenReturn(Optional.of(clubPublico));
        when(authz.canViewClubContent(1)).thenReturn(true);
        when(historialRepo.findByClubIdClub(1)).thenReturn(List.of(hPublico));

        List<HistorialClubDTO> resultado = service.obtenerPorClub(1);
        assertEquals(1, resultado.size());
        assertEquals(1, resultado.get(0).getIdClub());

        when(clubRepo.findById(2)).thenReturn(Optional.of(clubPrivado));
        when(authz.canViewClubContent(2)).thenReturn(false);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> service.obtenerPorClub(2)
        );
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    }

    @Test
    void obtenerPorIdRechazaClubPrivadoSinAcceso() {
        HistorialClub hPrivado = new HistorialClub(clubPrivado, libro, "2026-12");
        hPrivado.setIdHistorial(9);
        when(historialRepo.findById(9)).thenReturn(Optional.of(hPrivado));
        when(authz.canViewClubContent(2)).thenReturn(false);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> service.obtenerPorId(9)
        );
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    }

    @Test
    void obtenerPorLibroFiltraClubesPrivadosSinPermiso() {
        HistorialClub hPublico = new HistorialClub(clubPublico, libro, "2026-11");
        HistorialClub hPrivado = new HistorialClub(clubPrivado, libro, "2026-12");
        when(historialRepo.findByLibroIdLibro(10)).thenReturn(List.of(hPublico, hPrivado));
        when(authz.canViewClubContent(1)).thenReturn(true);
        when(authz.canViewClubContent(2)).thenReturn(false);

        List<HistorialClubDTO> visibles = service.obtenerPorLibro(10);
        assertEquals(1, visibles.size());
        assertEquals(1, visibles.get(0).getIdClub());
    }

    @Test
    void crearConMesAnioInvalidoLanzaBadRequest() {
        HistorialClubInputDTO dto = new HistorialClubInputDTO(1, 10, "2026-13");
        assertThrows(BadRequestException.class, () -> service.crear(dto));
        verify(historialRepo, never()).save(any());
    }

    @Test
    void crearDuplicadoMismoClubYPeriodoLanzaConflict() {
        HistorialClub existente = new HistorialClub(clubPublico, libro, "2026-12");
        when(clubRepo.findById(1)).thenReturn(Optional.of(clubPublico));
        when(libroRepo.findById(10)).thenReturn(Optional.of(libro));
        when(historialRepo.findFirstByClubIdClubAndMesAnioOrderByIdHistorialDesc(1, "2026-12"))
                .thenReturn(Optional.of(existente));

        assertThrows(ConflictException.class, () -> service.crear(new HistorialClubInputDTO(1, 10, "2026-12")));
        verify(historialRepo, never()).save(any());
    }

    @Test
    void actualizarBloqueaReasignacionDeClub() {
        HistorialClub existente = new HistorialClub(clubPublico, libro, "2026-11");
        existente.setIdHistorial(5);
        when(historialRepo.findById(5)).thenReturn(Optional.of(existente));

        HistorialClubInputDTO cambioClub = new HistorialClubInputDTO(2, 10, "2026-12");

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> service.actualizar(5, cambioClub)
        );
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
        verify(historialRepo, never()).save(any());
    }
}

package com.utn.chapterone.services;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.utn.chapterone.dto.solicitud.SolicitudInputDTO;
import com.utn.chapterone.dto.solicitud.SolicitudOutputDTO;
import com.utn.chapterone.dto.solicitud.SolicitudPendienteDTO;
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
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.server.ResponseStatusException;

import java.sql.Date;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SolicitudServiceTest {

    @Mock private SolicitudRepository solicitudRepository;
    @Mock private UsuarioRepository usuarioRepository;
    @Mock private ClubRepository clubRepository;
    @Mock private AuthorizationService authz;

    @InjectMocks
    private SolicitudService solicitudService;

    private Usuario lector;
    private Usuario adminClub;
    private Club clubPublico;
    private Club clubPrivado;

    @BeforeEach
    void setUp() {
        lector = new Usuario();
        lector.setIdUsuario(2);
        lector.setUsername("bruno.reader");

        adminClub = new Usuario();
        adminClub.setIdUsuario(1);
        adminClub.setUsername("ana.admin");

        clubPublico = new Club();
        clubPublico.setIdClub(10);
        clubPublico.setNombreClub("Club Fantasia");
        clubPublico.setAdmin(adminClub);
        clubPublico.setPrivado(false);

        clubPrivado = new Club();
        clubPrivado.setIdClub(20);
        clubPrivado.setNombreClub("Club Misterio");
        clubPrivado.setAdmin(adminClub);
        clubPrivado.setPrivado(true);
    }

    @Test
    void crearEnClubPublicoAceptaDirectamente() {
        when(authz.currentUserId()).thenReturn(2);
        when(usuarioRepository.findById(2)).thenReturn(Optional.of(lector));
        when(clubRepository.findById(10)).thenReturn(Optional.of(clubPublico));
        when(solicitudRepository.findTopByUsuario_IdUsuarioAndClub_IdClubOrderByIdSolicitudDesc(2, 10))
                .thenReturn(Optional.empty());
        when(solicitudRepository.save(any(Solicitud.class))).thenAnswer(inv -> {
            Solicitud s = inv.getArgument(0);
            s.setIdSolicitud(101);
            return s;
        });

        SolicitudInputDTO input = new SolicitudInputDTO();
        input.setIdClub(10);

        SolicitudOutputDTO out = solicitudService.crear(input);

        assertEquals(101, out.getIdSolicitud());
        assertEquals(10, out.getIdClub());
        assertEquals(2, out.getIdUsuario());
        assertEquals("Aceptado", out.getEstado());
        assertEquals("miembro", out.getRol());
        assertNotNull(out.getFechaSolicitud());
        assertNotNull(out.getFechaUnion());
    }

    @Test
    void crearEnClubPrivadoQuedaPendiente() {
        when(authz.currentUserId()).thenReturn(2);
        when(usuarioRepository.findById(2)).thenReturn(Optional.of(lector));
        when(clubRepository.findById(20)).thenReturn(Optional.of(clubPrivado));
        when(solicitudRepository.findTopByUsuario_IdUsuarioAndClub_IdClubOrderByIdSolicitudDesc(2, 20))
                .thenReturn(Optional.empty());
        when(solicitudRepository.save(any(Solicitud.class))).thenAnswer(inv -> {
            Solicitud s = inv.getArgument(0);
            s.setIdSolicitud(102);
            return s;
        });

        SolicitudInputDTO input = new SolicitudInputDTO();
        input.setIdClub(20);

        SolicitudOutputDTO out = solicitudService.crear(input);

        assertEquals(102, out.getIdSolicitud());
        assertEquals("Pendiente", out.getEstado());
        assertNull(out.getRol());
        assertNotNull(out.getFechaSolicitud());
        assertNull(out.getFechaUnion());
    }

    @Test
    void crearReutilizaSolicitudRechazadaEnClubPrivado() {
        Solicitud rechazada = new Solicitud();
        rechazada.setIdSolicitud(50);
        rechazada.setUsuario(lector);
        rechazada.setClub(clubPrivado);
        rechazada.setEstado("Rechazado");

        when(authz.currentUserId()).thenReturn(2);
        when(usuarioRepository.findById(2)).thenReturn(Optional.of(lector));
        when(clubRepository.findById(20)).thenReturn(Optional.of(clubPrivado));
        when(solicitudRepository.findTopByUsuario_IdUsuarioAndClub_IdClubOrderByIdSolicitudDesc(2, 20))
                .thenReturn(Optional.of(rechazada));
        when(solicitudRepository.save(any(Solicitud.class))).thenAnswer(inv -> inv.getArgument(0));

        SolicitudInputDTO input = new SolicitudInputDTO();
        input.setIdClub(20);

        SolicitudOutputDTO out = solicitudService.crear(input);

        assertEquals(50, out.getIdSolicitud(), "Debe reutilizar la fila rechazada en vez de duplicar");
        assertEquals("Pendiente", out.getEstado());
        assertNull(out.getRol());
        assertNull(out.getFechaUnion());
    }

    @Test
    void crearReutilizaSolicitudRechazadaEnClubPublicoYAcepta() {
        Solicitud rechazada = new Solicitud();
        rechazada.setIdSolicitud(51);
        rechazada.setUsuario(lector);
        rechazada.setClub(clubPublico);
        rechazada.setEstado("Rechazado");

        when(authz.currentUserId()).thenReturn(2);
        when(usuarioRepository.findById(2)).thenReturn(Optional.of(lector));
        when(clubRepository.findById(10)).thenReturn(Optional.of(clubPublico));
        when(solicitudRepository.findTopByUsuario_IdUsuarioAndClub_IdClubOrderByIdSolicitudDesc(2, 10))
                .thenReturn(Optional.of(rechazada));
        when(solicitudRepository.save(any(Solicitud.class))).thenAnswer(inv -> inv.getArgument(0));

        SolicitudInputDTO input = new SolicitudInputDTO();
        input.setIdClub(10);

        SolicitudOutputDTO out = solicitudService.crear(input);

        assertEquals(51, out.getIdSolicitud());
        assertEquals("Aceptado", out.getEstado());
        assertEquals("miembro", out.getRol());
        assertNotNull(out.getFechaUnion());
    }

    @Test
    void crearRechazaDuplicadoSiYaEstaPendienteInclusoEnMinuscula() {
        Solicitud pendiente = new Solicitud();
        pendiente.setIdSolicitud(60);
        pendiente.setUsuario(lector);
        pendiente.setClub(clubPrivado);
        pendiente.setEstado("pendiente");

        when(authz.currentUserId()).thenReturn(2);
        when(usuarioRepository.findById(2)).thenReturn(Optional.of(lector));
        when(clubRepository.findById(20)).thenReturn(Optional.of(clubPrivado));
        when(solicitudRepository.findTopByUsuario_IdUsuarioAndClub_IdClubOrderByIdSolicitudDesc(2, 20))
                .thenReturn(Optional.of(pendiente));

        SolicitudInputDTO input = new SolicitudInputDTO();
        input.setIdClub(20);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> solicitudService.crear(input));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(solicitudRepository, never()).save(any());
    }

    @Test
    void crearRechazaDuplicadoSiYaEsMiembro() {
        Solicitud aceptada = new Solicitud();
        aceptada.setIdSolicitud(61);
        aceptada.setUsuario(lector);
        aceptada.setClub(clubPublico);
        aceptada.setEstado("Aceptado");

        when(authz.currentUserId()).thenReturn(2);
        when(usuarioRepository.findById(2)).thenReturn(Optional.of(lector));
        when(clubRepository.findById(10)).thenReturn(Optional.of(clubPublico));
        when(solicitudRepository.findTopByUsuario_IdUsuarioAndClub_IdClubOrderByIdSolicitudDesc(2, 10))
                .thenReturn(Optional.of(aceptada));

        SolicitudInputDTO input = new SolicitudInputDTO();
        input.setIdClub(10);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> solicitudService.crear(input));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(solicitudRepository, never()).save(any());
    }

    @Test
    void crearRechazaSiEsAdministradorDelClub() {
        when(authz.currentUserId()).thenReturn(1);
        when(usuarioRepository.findById(1)).thenReturn(Optional.of(adminClub));
        when(clubRepository.findById(20)).thenReturn(Optional.of(clubPrivado));

        SolicitudInputDTO input = new SolicitudInputDTO();
        input.setIdClub(20);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> solicitudService.crear(input));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verify(solicitudRepository, never()).save(any());
    }

    @Test
    void crearRechazaClubInexistenteCon404() {
        when(authz.currentUserId()).thenReturn(2);
        when(usuarioRepository.findById(2)).thenReturn(Optional.of(lector));
        when(clubRepository.findById(999)).thenReturn(Optional.empty());

        SolicitudInputDTO input = new SolicitudInputDTO();
        input.setIdClub(999);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> solicitudService.crear(input));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void crearRechazaSinIdClubCon400() {
        when(authz.currentUserId()).thenReturn(2);

        SolicitudInputDTO input = new SolicitudInputDTO();
        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> solicitudService.crear(input));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void obtenerMiSolicitudPorClubNormalizaEstadoLegacy() {
        Solicitud legacy = new Solicitud();
        legacy.setIdSolicitud(70);
        legacy.setUsuario(lector);
        legacy.setClub(clubPrivado);
        legacy.setEstado("pendiente");

        when(authz.currentUserId()).thenReturn(2);
        when(solicitudRepository.findTopByUsuario_IdUsuarioAndClub_IdClubOrderByIdSolicitudDesc(2, 20))
                .thenReturn(Optional.of(legacy));

        Optional<SolicitudOutputDTO> resultado = solicitudService.obtenerMiSolicitudPorClub(20);

        assertTrue(resultado.isPresent());
        assertEquals(70, resultado.get().getIdSolicitud());
        assertEquals("Pendiente", resultado.get().getEstado());
    }

    @Test
    void obtenerMiSolicitudPorClubDevuelveVacioSiNoExiste() {
        when(authz.currentUserId()).thenReturn(2);
        when(solicitudRepository.findTopByUsuario_IdUsuarioAndClub_IdClubOrderByIdSolicitudDesc(2, 20))
                .thenReturn(Optional.empty());

        assertTrue(solicitudService.obtenerMiSolicitudPorClub(20).isEmpty());
    }

    @Test
    void clubSerializaCampoPrivadoEnJson() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        String json = mapper.writeValueAsString(clubPrivado);
        assertTrue(json.contains("\"privado\":true"), "Club debe serializar el campo privado en JSON");
    }

    @Test
    void obtenerPendientesPorClubDevuelveDTOConPerfilBasicoYSinEmail() throws Exception {
        lector.setNombre("Bruno");
        lector.setApellido("Lector");
        lector.setEmail("bruno@example.com");
        lector.setUrlFotoPerfil("/uploads/bruno.png");

        Date fechaSolic = Date.valueOf(LocalDate.of(2026, 4, 1));
        Solicitud pendiente = new Solicitud();
        pendiente.setIdSolicitud(80);
        pendiente.setUsuario(lector);
        pendiente.setClub(clubPrivado);
        pendiente.setEstado("pendiente");
        pendiente.setFechaSolicitud(fechaSolic);

        when(clubRepository.existsById(20)).thenReturn(true);
        when(solicitudRepository.findPendientesPorClub(20)).thenReturn(List.of(pendiente));

        List<SolicitudPendienteDTO> resultado = solicitudService.obtenerPendientesPorClub(20);

        assertEquals(1, resultado.size());
        SolicitudPendienteDTO dto = resultado.get(0);
        assertEquals(80, dto.getIdSolicitud());
        assertEquals(20, dto.getIdClub());
        assertEquals("Pendiente", dto.getEstado());
        assertEquals(fechaSolic, dto.getFechaSolicitud());
        assertEquals(2, dto.getIdUsuario());
        assertEquals("Bruno", dto.getNombre());
        assertEquals("Lector", dto.getApellido());
        assertEquals("bruno.reader", dto.getUsername());
        assertEquals("/uploads/bruno.png", dto.getUrlFotoPerfil());

        String json = new ObjectMapper().writeValueAsString(dto);
        assertFalse(json.contains("email"), "El DTO no debe exponer email");
        assertFalse(json.contains("bruno@example.com"), "El DTO no debe serializar el email del solicitante");
    }

    @Test
    void obtenerPendientesPorClubLanza404SiClubNoExiste() {
        when(clubRepository.existsById(999)).thenReturn(false);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> solicitudService.obtenerPendientesPorClub(999)
        );
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
        verify(solicitudRepository, never()).findPendientesPorClub(any());
    }

    @Test
    void aceptarSolicitudPendienteActualizaEstadoRolYFechaUnionPreservandoFechaSolicitud() {
        Date fechaSolic = Date.valueOf(LocalDate.of(2026, 4, 1));
        Solicitud pendiente = new Solicitud();
        pendiente.setIdSolicitud(81);
        pendiente.setUsuario(lector);
        pendiente.setClub(clubPrivado);
        pendiente.setEstado("Pendiente");
        pendiente.setFechaSolicitud(fechaSolic);

        when(solicitudRepository.findByIdForUpdate(81)).thenReturn(Optional.of(pendiente));
        when(authz.isExactClubAdmin(20)).thenReturn(true);
        when(solicitudRepository.save(any(Solicitud.class))).thenAnswer(inv -> inv.getArgument(0));

        SolicitudOutputDTO out = solicitudService.aceptar(81);

        assertEquals("Aceptado", out.getEstado());
        assertEquals("miembro", out.getRol());
        assertEquals(fechaSolic, out.getFechaSolicitud());
        assertNotNull(out.getFechaUnion());
    }

    @Test
    void aceptarSolicitudConCasingLegacyFunciona() {
        Solicitud pendiente = new Solicitud();
        pendiente.setIdSolicitud(82);
        pendiente.setUsuario(lector);
        pendiente.setClub(clubPrivado);
        pendiente.setEstado("pendiente");

        when(solicitudRepository.findByIdForUpdate(82)).thenReturn(Optional.of(pendiente));
        when(authz.isExactClubAdmin(20)).thenReturn(true);
        when(solicitudRepository.save(any(Solicitud.class))).thenAnswer(inv -> inv.getArgument(0));

        SolicitudOutputDTO out = solicitudService.aceptar(82);

        assertEquals("Aceptado", out.getEstado());
        assertEquals("miembro", out.getRol());
    }

    @Test
    void aceptarSolicitudSinPermisosLanzaAccessDenied() {
        Solicitud pendiente = new Solicitud();
        pendiente.setIdSolicitud(86);
        pendiente.setUsuario(lector);
        pendiente.setClub(clubPrivado);
        pendiente.setEstado("Pendiente");

        when(solicitudRepository.findByIdForUpdate(86)).thenReturn(Optional.of(pendiente));
        when(authz.isExactClubAdmin(20)).thenReturn(false);

        assertThrows(AccessDeniedException.class, () -> solicitudService.aceptar(86));
        verify(solicitudRepository, never()).save(any());
    }

    @Test
    void aceptarSolicitudYaProcesadaLanza409() {
        Solicitud aceptada = new Solicitud();
        aceptada.setIdSolicitud(83);
        aceptada.setUsuario(lector);
        aceptada.setClub(clubPrivado);
        aceptada.setEstado("Aceptado");

        when(solicitudRepository.findByIdForUpdate(83)).thenReturn(Optional.of(aceptada));
        when(authz.isExactClubAdmin(20)).thenReturn(true);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> solicitudService.aceptar(83));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(solicitudRepository, never()).save(any());
    }

    @Test
    void aceptarSolicitudInexistenteLanza404() {
        when(solicitudRepository.findByIdForUpdate(999)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> solicitudService.aceptar(999));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void rechazarSolicitudPendienteActualizaEstadoYLimpiaRolYFechaUnion() {
        Date fechaSolic = Date.valueOf(LocalDate.of(2026, 4, 2));
        Solicitud pendiente = new Solicitud();
        pendiente.setIdSolicitud(84);
        pendiente.setUsuario(lector);
        pendiente.setClub(clubPrivado);
        pendiente.setEstado("Pendiente");
        pendiente.setFechaSolicitud(fechaSolic);
        pendiente.setRol("miembro");
        pendiente.setFechaUnion(fechaSolic);

        when(solicitudRepository.findByIdForUpdate(84)).thenReturn(Optional.of(pendiente));
        when(authz.isExactClubAdmin(20)).thenReturn(true);
        when(solicitudRepository.save(any(Solicitud.class))).thenAnswer(inv -> inv.getArgument(0));

        SolicitudOutputDTO out = solicitudService.rechazar(84);

        assertEquals("Rechazado", out.getEstado());
        assertNull(out.getRol());
        assertNull(out.getFechaUnion());
        assertEquals(fechaSolic, out.getFechaSolicitud());
    }

    @Test
    void rechazarSolicitudYaProcesadaLanza409() {
        Solicitud rechazada = new Solicitud();
        rechazada.setIdSolicitud(85);
        rechazada.setUsuario(lector);
        rechazada.setClub(clubPrivado);
        rechazada.setEstado("Rechazado");

        when(solicitudRepository.findByIdForUpdate(85)).thenReturn(Optional.of(rechazada));
        when(authz.isExactClubAdmin(20)).thenReturn(true);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> solicitudService.rechazar(85));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(solicitudRepository, never()).save(any());
    }
}

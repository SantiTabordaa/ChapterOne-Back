package com.utn.chapterone.services;

import tools.jackson.databind.ObjectMapper;
import com.utn.chapterone.dto.club.ClubDetalleDTO;
import com.utn.chapterone.dto.club.ClubInputDTO;
import com.utn.chapterone.dto.club.LibroMesInputDTO;
import com.utn.chapterone.dto.resena.ResenaOutputDTO;
import com.utn.chapterone.entities.Autor;
import com.utn.chapterone.entities.Club;
import com.utn.chapterone.entities.Genero;
import com.utn.chapterone.entities.HistorialClub;
import com.utn.chapterone.entities.Lectura;
import com.utn.chapterone.entities.Libro;
import com.utn.chapterone.entities.PosteoClub;
import com.utn.chapterone.entities.Resena;
import com.utn.chapterone.entities.Solicitud;
import com.utn.chapterone.entities.Usuario;
import com.utn.chapterone.exceptions.BadRequestException;
import com.utn.chapterone.exceptions.ConflictException;
import com.utn.chapterone.exceptions.ResourceNotFoundException;
import com.utn.chapterone.repositories.ClubRepository;
import com.utn.chapterone.repositories.GeneroRepository;
import com.utn.chapterone.repositories.HistorialClubRepository;
import com.utn.chapterone.repositories.LecturaRepository;
import com.utn.chapterone.repositories.LibroRepository;
import com.utn.chapterone.repositories.PosteoClubRepository;
import com.utn.chapterone.repositories.ResenaRepository;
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

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ClubServiceTest {

    @Mock private ClubRepository clubRepository;
    @Mock private SolicitudRepository solicitudRepository;
    @Mock private UsuarioRepository usuarioRepository;
    @Mock private GeneroRepository generoRepository;
    @Mock private LibroRepository libroRepository;
    @Mock private HistorialClubRepository historialClubRepository;
    @Mock private PosteoClubRepository posteoClubRepository;
    @Mock private ResenaRepository resenaRepository;
    @Mock private LecturaRepository lecturaRepository;
    @Mock private PosteoClubService posteoClubService;
    @Mock private ResenaService resenaService;
    @Mock private AuthorizationService authz;

    @InjectMocks
    private ClubService clubService;

    private Usuario adminClub;
    private Usuario miembro;
    private Club clubPublico;
    private Club clubPrivado;
    private Libro libroMes;
    private HistorialClub historial;

    @BeforeEach
    void setUp() {
        adminClub = new Usuario();
        adminClub.setIdUsuario(10);
        adminClub.setNombre("Clara");
        adminClub.setApellido("Gómez");
        adminClub.setUsername("clara.club");
        adminClub.setEmail("clara.privado@example.com");
        adminClub.setPassword("hashed-secret");
        adminClub.setRol("user");
        adminClub.setUrlFotoPerfil("/uploads/usuarios/clara.jpg");

        miembro = new Usuario();
        miembro.setIdUsuario(20);
        miembro.setNombre("Mateo");
        miembro.setApellido("Pérez");
        miembro.setUsername("mateo.lector");
        miembro.setEmail("mateo.privado@example.com");
        miembro.setPassword("hashed-secret-2");
        miembro.setRol("user");

        Genero genero = new Genero();
        genero.setIdGenero(3);
        genero.setNombreGen("Fantasía");

        Autor autor = new Autor();
        autor.setIdAutor(7);
        autor.setNombre("Brandon");
        autor.setApellido("Sanderson");

        libroMes = new Libro();
        libroMes.setIdLibro(55);
        libroMes.setTitulo("El imperio final");
        libroMes.setUrlPortada("/uploads/libros/imperio.jpg");
        libroMes.setAutores(List.of(autor));
        libroMes.setGeneros(List.of(genero));

        clubPublico = new Club("Lectores de Fantasía", "Club abierto", genero, adminClub, false);
        clubPublico.setIdClub(1);

        clubPrivado = new Club("Círculo Secreto", "Solo miembros", genero, adminClub, true);
        clubPrivado.setIdClub(2);

        historial = new HistorialClub(clubPublico, libroMes, "2026-12");
        historial.setIdHistorial(100);

        lenient().when(posteoClubService.toDto(any())).thenCallRealMethod();
        lenient().when(resenaService.toOutputDTO(any(), anyBoolean())).thenCallRealMethod();
    }

    private Resena crearResena(int id, Usuario autor, double puntaje, boolean denunciada, String motivo) {
        Lectura lectura = new Lectura();
        lectura.setIdLectura(id * 10);
        lectura.setUsuario(autor);
        lectura.setLibro(libroMes);

        Resena r = new Resena();
        r.setIdResena(id);
        r.setLectura(lectura);
        r.setPuntaje(puntaje);
        r.setContenido("Reseña de " + autor.getUsername());
        r.setFechaResena(LocalDate.of(2026, 12, 1));
        r.setDenunciada(denunciada);
        r.setMotivoDenuncia(motivo);
        return r;
    }

    @Test
    void obtenerDetalleClubPublicoComoInvitadoExponeContenidoPublicoIncluidosPosteos() throws Exception {
        when(clubRepository.findById(1)).thenReturn(Optional.of(clubPublico));
        when(authz.isClubMember(1)).thenReturn(false);
        when(authz.isClubAdmin(1)).thenReturn(false);
        when(authz.canViewClubContent(1)).thenReturn(true);
        when(solicitudRepository.contarMiembrosAceptadosExcluyendoAdmin(1, 10)).thenReturn(3L);
        when(historialClubRepository.findFirstByClubIdClubOrderByIdHistorialDesc(1)).thenReturn(Optional.of(historial));
        when(lecturaRepository.obtenerValoracionPromedio(55)).thenReturn(4.666);

        Resena rAdmin = crearResena(1, adminClub, 5.0, false, null);
        Resena rMiembro = crearResena(2, miembro, 4.0, false, null);
        when(resenaRepository.findResenasDeMiembrosPorClubYLibro(1, 55, 10))
                .thenReturn(List.of(rAdmin, rMiembro));

        PosteoClub posteo = new PosteoClub();
        posteo.setIdPosteo(77);
        posteo.setContenido("Debate abierto");
        posteo.setFechaHoraCreacion(LocalDateTime.of(2026, 12, 2, 18, 0));
        posteo.setUsuario(adminClub);
        when(posteoClubRepository.findByClubIdClubOrderByFechaHoraCreacionDescIdPosteoDesc(1))
                .thenReturn(List.of(posteo));

        Solicitud solMiembro = new Solicitud();
        solMiembro.setIdSolicitud(11);
        solMiembro.setClub(clubPublico);
        solMiembro.setUsuario(miembro);
        solMiembro.setEstado("Aceptado");
        when(solicitudRepository.findMiembrosAceptadosPorClubExcluyendoAdmin(1, 10))
                .thenReturn(List.of(solMiembro));

        ClubDetalleDTO dto = clubService.obtenerDetalle(1);

        assertEquals(1, dto.getIdClub());
        assertEquals("Lectores de Fantasía", dto.getNombreClub());
        assertEquals("Fantasía", dto.getGenero());
        assertFalse(dto.getEsPrivado());
        assertEquals(4L, dto.getCantidadMiembros()); // 3 aceptados + 1 admin del club
        assertFalse(dto.getEsMiembro());
        assertFalse(dto.getPuedeGestionar());
        assertTrue(dto.getPuedeVerContenidoInterno());
        assertTrue(dto.getPuedeVerPosteos());
        assertEquals(4.5, dto.getPromedioClubLibroMes());
        assertEquals(2L, dto.getCantidadResenasClub());
        assertNotNull(dto.getLibroMes());
        assertEquals("El imperio final", dto.getLibroMes().getTitulo());
        assertEquals(4.67, dto.getLibroMes().getValoracionGeneral());
        assertEquals(1, dto.getLibroMes().getAutores().size());
        assertEquals(1, dto.getPosteos().size());
        assertEquals("Debate abierto", dto.getPosteos().get(0).getContenido());
        assertEquals(2, dto.getMiembros().size());
        assertTrue(dto.getMiembros().get(0).getEsAdminClub());
        assertEquals("clara.club", dto.getMiembros().get(0).getUsername());
        assertFalse(dto.getMiembros().get(1).getEsAdminClub());
        assertEquals("mateo.lector", dto.getMiembros().get(1).getUsername());

        // Verificar que la serialización JSON no filtra datos privados de usuarios
        ObjectMapper mapper = new ObjectMapper();
        String json = mapper.writeValueAsString(dto);
        assertFalse(json.contains("clara.privado@example.com"));
        assertFalse(json.contains("mateo.privado@example.com"));
        assertFalse(json.contains("hashed-secret"));
        assertFalse(json.contains("\"email\""));
        assertFalse(json.contains("\"password\""));
        assertFalse(json.contains("\"rol\":\"user\""));
    }

    @Test
    void obtenerDetalleClubPublicoComoMiembroSiMuestraPosteosSinDatosPrivados() throws Exception {
        when(clubRepository.findById(1)).thenReturn(Optional.of(clubPublico));
        when(authz.isClubMember(1)).thenReturn(true);
        when(authz.isClubAdmin(1)).thenReturn(false);
        when(authz.canViewClubContent(1)).thenReturn(true);
        when(solicitudRepository.contarMiembrosAceptadosExcluyendoAdmin(1, 10)).thenReturn(3L);
        when(historialClubRepository.findFirstByClubIdClubOrderByIdHistorialDesc(1)).thenReturn(Optional.empty());

        PosteoClub posteo = new PosteoClub();
        posteo.setIdPosteo(77);
        posteo.setContenido("Bienvenidos al mes de diciembre");
        posteo.setFechaHoraCreacion(LocalDateTime.of(2026, 12, 2, 18, 0));
        posteo.setUsuario(adminClub);
        when(posteoClubRepository.findByClubIdClubOrderByFechaHoraCreacionDescIdPosteoDesc(1)).thenReturn(List.of(posteo));

        ClubDetalleDTO dto = clubService.obtenerDetalle(1);

        assertTrue(dto.getEsMiembro());
        assertTrue(dto.getPuedeVerPosteos());
        assertEquals(1, dto.getPosteos().size());
        assertEquals("clara.club", dto.getPosteos().get(0).getUsuario().getUsername());

        ObjectMapper mapper = new ObjectMapper();
        String json = mapper.writeValueAsString(dto);
        assertFalse(json.contains("clara.privado@example.com"));
        assertFalse(json.contains("\"email\""));
        assertFalse(json.contains("\"password\""));
        assertFalse(json.contains("\"rol\":\"user\""));
    }

    @Test
    void obtenerDetalleClubPrivadoComoNoMiembroOcultaContenidoInternoYLibroDelMes() {
        when(clubRepository.findById(2)).thenReturn(Optional.of(clubPrivado));
        when(authz.isClubMember(2)).thenReturn(false);
        when(authz.isClubAdmin(2)).thenReturn(false);
        when(authz.canViewClubContent(2)).thenReturn(false);
        when(solicitudRepository.contarMiembrosAceptadosExcluyendoAdmin(2, 10)).thenReturn(5L);

        ClubDetalleDTO dto = clubService.obtenerDetalle(2);

        assertTrue(dto.getEsPrivado());
        assertEquals(6L, dto.getCantidadMiembros());
        assertFalse(dto.getEsMiembro());
        assertFalse(dto.getPuedeGestionar());
        assertFalse(dto.getPuedeVerContenidoInterno());
        assertFalse(dto.getPuedeVerPosteos());
        assertNull(dto.getMesAnio());
        assertNull(dto.getLibroMes());
        assertNull(dto.getPromedioClubLibroMes());
        assertNull(dto.getCantidadResenasClub());
        assertTrue(dto.getPosteos().isEmpty());
        assertTrue(dto.getMiembros().isEmpty());
        verify(historialClubRepository, never()).findFirstByClubIdClubOrderByIdHistorialDesc(any());
        verify(resenaRepository, never()).findResenasDeMiembrosPorClubYLibro(any(), any(), any());
        verify(posteoClubRepository, never()).findByClubIdClubOrderByFechaHoraCreacionDescIdPosteoDesc(any());
        verify(solicitudRepository, never()).findMiembrosAceptadosPorClubExcluyendoAdmin(any(), any());
    }

    @Test
    void obtenerDetalleClubPrivadoComoAdminGlobalNoMiembroPuedeVerYGestionarSinSerMiembro() {
        when(clubRepository.findById(2)).thenReturn(Optional.of(clubPrivado));
        when(authz.isClubMember(2)).thenReturn(false);
        when(authz.isClubAdmin(2)).thenReturn(true);
        when(authz.canViewClubContent(2)).thenReturn(true);
        when(solicitudRepository.contarMiembrosAceptadosExcluyendoAdmin(2, 10)).thenReturn(2L);
        when(historialClubRepository.findFirstByClubIdClubOrderByIdHistorialDesc(2)).thenReturn(Optional.of(historial));
        when(lecturaRepository.obtenerValoracionPromedio(55)).thenReturn(4.2);
        when(resenaRepository.findResenasDeMiembrosPorClubYLibro(2, 55, 10)).thenReturn(List.of());
        when(posteoClubRepository.findByClubIdClubOrderByFechaHoraCreacionDescIdPosteoDesc(2)).thenReturn(List.of());

        ClubDetalleDTO dto = clubService.obtenerDetalle(2);

        assertEquals(3L, dto.getCantidadMiembros()); // 2 aceptados + admin del club (no cuenta al admin global)
        assertFalse(dto.getEsMiembro());
        assertTrue(dto.getPuedeGestionar());
        assertTrue(dto.getPuedeVerContenidoInterno());
        assertTrue(dto.getPuedeVerPosteos());
    }

    @Test
    void obtenerResenasLibroMesClubPrivadoRechazaNoMiembroCon403() {
        when(clubRepository.findById(2)).thenReturn(Optional.of(clubPrivado));
        when(authz.isAdmin()).thenReturn(false);
        when(authz.canViewClubContent(2)).thenReturn(false);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> clubService.obtenerResenasLibroMes(2)
        );
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    }

    @Test
    void obtenerResenasLibroMesOcultaMotivoDenunciaANoAdminsYLoMuestraAAdminGlobal() {
        Resena denunciada = crearResena(5, miembro, 3.0, true, "Contiene spoilers");

        when(clubRepository.findById(1)).thenReturn(Optional.of(clubPublico));
        when(authz.canViewClubContent(1)).thenReturn(true);
        when(historialClubRepository.findFirstByClubIdClubOrderByIdHistorialDesc(1)).thenReturn(Optional.of(historial));
        when(resenaRepository.findResenasDeMiembrosPorClubYLibro(1, 55, 10)).thenReturn(List.of(denunciada));

        // Como lector común: no recibe denunciada ni motivoDenuncia
        when(authz.isAdmin()).thenReturn(false);
        List<ResenaOutputDTO> paraLector = clubService.obtenerResenasLibroMes(1);
        assertEquals(1, paraLector.size());
        assertNull(paraLector.get(0).getDenunciada());
        assertNull(paraLector.get(0).getMotivoDenuncia());

        // Como admin global: recibe denunciada y motivoDenuncia
        when(authz.isAdmin()).thenReturn(true);
        List<ResenaOutputDTO> paraAdmin = clubService.obtenerResenasLibroMes(1);
        assertEquals(1, paraAdmin.size());
        assertTrue(paraAdmin.get(0).getDenunciada());
        assertEquals("Contiene spoilers", paraAdmin.get(0).getMotivoDenuncia());
    }

    @Test
    void obtenerDetalleClubInexistenteLanzaNotFound() {
        when(clubRepository.findById(999)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> clubService.obtenerDetalle(999));
    }

    @Test
    void eliminarMiembroBorraSolicitudesAceptadas() {
        Solicitud sol = new Solicitud();
        sol.setIdSolicitud(11);
        sol.setClub(clubPublico);
        sol.setUsuario(miembro);
        sol.setEstado("Aceptado");

        when(clubRepository.findById(1)).thenReturn(Optional.of(clubPublico));
        when(solicitudRepository.findSolicitudesAceptadasPorClubYUsuario(1, 20))
                .thenReturn(List.of(sol));

        clubService.eliminarMiembro(1, 20);

        verify(solicitudRepository).deleteAll(List.of(sol));
    }

    @Test
    void eliminarAdminDelClubLanzaBadRequest() {
        when(clubRepository.findById(1)).thenReturn(Optional.of(clubPublico));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> clubService.eliminarMiembro(1, 10)
        );
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verify(solicitudRepository, never()).deleteAll(any());
    }

    @Test
    void eliminarUsuarioNoMiembroLanzaNotFound() {
        when(clubRepository.findById(1)).thenReturn(Optional.of(clubPublico));
        when(solicitudRepository.findSolicitudesAceptadasPorClubYUsuario(1, 99))
                .thenReturn(List.of());

        assertThrows(ResourceNotFoundException.class, () -> clubService.eliminarMiembro(1, 99));
    }

    @Test
    void crearClubConLibroMesInicialRetornaDetalleYGuardaHistorial() {
        Genero genero = new Genero();
        genero.setIdGenero(3);
        genero.setNombreGen("Fantasía");

        ClubInputDTO input = new ClubInputDTO();
        input.setNombreClub("Club Nuevo");
        input.setDescripcion("Lecturas mensuales");
        input.setIdGenero(3);
        input.setEsPrivado(true);
        input.setIdLibroMes(55);

        when(authz.currentUserId()).thenReturn(10);
        when(usuarioRepository.findById(10)).thenReturn(Optional.of(adminClub));
        when(clubRepository.existsByNombreClubIgnoreCase("Club Nuevo")).thenReturn(false);
        when(generoRepository.findById(3)).thenReturn(Optional.of(genero));
        when(libroRepository.findById(55)).thenReturn(Optional.of(libroMes));
        when(clubRepository.save(any(Club.class))).thenAnswer(inv -> {
            Club c = inv.getArgument(0);
            c.setIdClub(7);
            return c;
        });
        when(historialClubRepository.save(any(HistorialClub.class))).thenAnswer(inv -> inv.getArgument(0));
        when(authz.isClubMember(7)).thenReturn(true);
        when(authz.isClubAdmin(7)).thenReturn(true);
        when(authz.canViewClubContent(7)).thenReturn(true);

        ClubDetalleDTO detalle = clubService.crear(input);

        assertEquals(7, detalle.getIdClub());
        assertEquals("Club Nuevo", detalle.getNombreClub());
        assertEquals(3, detalle.getIdGenero());
        assertEquals("Fantasía", detalle.getGenero());
        assertTrue(detalle.getEsPrivado());
        assertNotNull(detalle.getLibroMes());
        assertEquals(55, detalle.getLibroMes().getIdLibro());
        assertEquals(java.time.YearMonth.now().toString(), detalle.getMesAnio());
        verify(historialClubRepository).save(any(HistorialClub.class));
    }

    @Test
    void crearClubSinLibroMesInicialLanzaBadRequest() {
        ClubInputDTO input = new ClubInputDTO();
        input.setNombreClub("Club Sin Libro");
        input.setIdGenero(3);

        when(authz.currentUserId()).thenReturn(10);
        when(usuarioRepository.findById(10)).thenReturn(Optional.of(adminClub));

        assertThrows(BadRequestException.class, () -> clubService.crear(input));
        verify(clubRepository, never()).save(any());
    }

    @Test
    void crearClubNombreDuplicadoLanzaConflict() {
        ClubInputDTO input = new ClubInputDTO();
        input.setNombreClub("Club Lectura Pública");
        input.setIdGenero(3);
        input.setIdLibroMes(55);

        when(authz.currentUserId()).thenReturn(10);
        when(usuarioRepository.findById(10)).thenReturn(Optional.of(adminClub));
        when(clubRepository.existsByNombreClubIgnoreCase("Club Lectura Pública")).thenReturn(true);

        assertThrows(ConflictException.class, () -> clubService.crear(input));
        verify(clubRepository, never()).save(any());
    }

    @Test
    void actualizarClubActualizaCamposYRetornaDetalle() {
        Genero genero = new Genero();
        genero.setIdGenero(4);
        genero.setNombreGen("Terror");

        ClubInputDTO input = new ClubInputDTO();
        input.setNombreClub("Club Editado");
        input.setDescripcion("Nueva descripción");
        input.setIdGenero(4);
        input.setEsPrivado(true);

        when(clubRepository.findById(1)).thenReturn(Optional.of(clubPublico));
        when(clubRepository.existsByNombreClubIgnoreCaseAndIdClubNot("Club Editado", 1)).thenReturn(false);
        when(generoRepository.findById(4)).thenReturn(Optional.of(genero));
        when(clubRepository.save(any(Club.class))).thenAnswer(inv -> inv.getArgument(0));
        when(historialClubRepository.findFirstByClubIdClubOrderByIdHistorialDesc(1)).thenReturn(Optional.of(historial));

        ClubDetalleDTO detalle = clubService.actualizar(1, input);

        assertEquals("Club Editado", detalle.getNombreClub());
        assertEquals("Nueva descripción", detalle.getDescripcion());
        assertEquals(4, detalle.getIdGenero());
        assertEquals("Terror", detalle.getGenero());
        assertTrue(detalle.getEsPrivado());
    }

    @Test
    void establecerLibroMesActualizaHistorialDelMesActual() {
        Libro nuevoLibro = new Libro();
        nuevoLibro.setIdLibro(88);
        nuevoLibro.setTitulo("El Hobbit");
        nuevoLibro.setGeneros(List.of(clubPublico.getGenero()));

        LibroMesInputDTO input = new LibroMesInputDTO();
        input.setIdLibro(88);

        String mesActual = java.time.YearMonth.now().toString();

        when(clubRepository.findById(1)).thenReturn(Optional.of(clubPublico));
        when(libroRepository.findById(88)).thenReturn(Optional.of(nuevoLibro));
        when(authz.canViewClubContent(1)).thenReturn(true);
        when(historialClubRepository.findFirstByClubIdClubAndMesAnioOrderByIdHistorialDesc(1, mesActual))
                .thenReturn(Optional.of(historial));
        when(historialClubRepository.save(any(HistorialClub.class))).thenAnswer(inv -> inv.getArgument(0));

        ClubDetalleDTO detalle = clubService.establecerLibroMes(1, input);

        assertNotNull(detalle.getLibroMes());
        assertEquals(88, detalle.getLibroMes().getIdLibro());
        assertEquals("El Hobbit", detalle.getLibroMes().getTitulo());
    }

    @Test
    void establecerLibroMesConGeneroDistintoLanzaBadRequest() {
        Genero otroGenero = new Genero();
        otroGenero.setIdGenero(9);
        otroGenero.setNombreGen("Terror");

        Libro libroOtroGenero = new Libro();
        libroOtroGenero.setIdLibro(89);
        libroOtroGenero.setTitulo("It");
        libroOtroGenero.setGeneros(List.of(otroGenero));

        LibroMesInputDTO input = new LibroMesInputDTO();
        input.setIdLibro(89);

        when(clubRepository.findById(1)).thenReturn(Optional.of(clubPublico));
        when(libroRepository.findById(89)).thenReturn(Optional.of(libroOtroGenero));

        assertThrows(BadRequestException.class, () -> clubService.establecerLibroMes(1, input));
        verify(historialClubRepository, never()).save(any());
    }

    @Test
    void eliminarClubEliminaHistorialesYClub() {
        when(clubRepository.findById(1)).thenReturn(Optional.of(clubPublico));
        when(historialClubRepository.findByClubIdClub(1)).thenReturn(List.of(historial));

        clubService.eliminar(1);

        verify(historialClubRepository).deleteAll(List.of(historial));
        verify(clubRepository).delete(clubPublico);
    }
}

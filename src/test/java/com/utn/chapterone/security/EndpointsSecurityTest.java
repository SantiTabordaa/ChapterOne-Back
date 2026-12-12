package com.utn.chapterone.security;

import com.utn.chapterone.config.SecurityConfig;
import com.utn.chapterone.controllers.AuthController;
import com.utn.chapterone.controllers.ClubController;
import com.utn.chapterone.controllers.GeneroController;
import com.utn.chapterone.controllers.HistorialClubController;
import com.utn.chapterone.controllers.PosteoClubController;
import com.utn.chapterone.controllers.ResenaController;
import com.utn.chapterone.controllers.SolicitudController;
import com.utn.chapterone.dto.PosteoClubDTO.PosteoClubDTO;
import com.utn.chapterone.dto.club.ClubDetalleDTO;
import com.utn.chapterone.dto.club.ClubListadoDTO;
import com.utn.chapterone.dto.club.HistorialClubDTO;
import com.utn.chapterone.dto.genero.GeneroDTO;
import com.utn.chapterone.dto.genero.GeneroInputDTO;
import com.utn.chapterone.dto.resena.ResenaInputDTO;
import com.utn.chapterone.dto.resena.ResenaOutputDTO;
import com.utn.chapterone.dto.solicitud.SolicitudInputDTO;
import com.utn.chapterone.dto.solicitud.SolicitudOutputDTO;
import com.utn.chapterone.dto.solicitud.SolicitudUpdateDTO;
import com.utn.chapterone.entities.Club;
import com.utn.chapterone.entities.Genero;
import com.utn.chapterone.entities.HistorialClub;
import com.utn.chapterone.entities.Lectura;
import com.utn.chapterone.entities.Resena;
import com.utn.chapterone.entities.Solicitud;
import com.utn.chapterone.entities.Usuario;
import com.utn.chapterone.exceptions.GlobalExceptionHandler;
import com.utn.chapterone.repositories.*;
import com.utn.chapterone.services.ClubService;
import com.utn.chapterone.services.GeneroService;
import com.utn.chapterone.services.HistorialClubService;
import com.utn.chapterone.services.PasswordResetService;
import com.utn.chapterone.services.PosteoClubService;
import com.utn.chapterone.services.ResenaService;
import com.utn.chapterone.services.SolicitudService;
import com.utn.chapterone.services.UsuarioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest({
        SolicitudController.class,
        ClubController.class,
        PosteoClubController.class,
        HistorialClubController.class,
        ResenaController.class,
        GeneroController.class,
        AuthController.class
})
@Import({
        EndpointsSecurityTest.TestSecurityWebConfig.class,
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        AuthorizationService.class,
        GlobalExceptionHandler.class
})
class EndpointsSecurityTest {

    @TestConfiguration
    @EnableWebSecurity
    static class TestSecurityWebConfig {
    }

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean private SolicitudService solicitudService;
    @MockitoBean private ClubService clubService;
    @MockitoBean private PosteoClubService posteoClubService;
    @MockitoBean private HistorialClubService historialClubService;
    @MockitoBean private ResenaService resenaService;
    @MockitoBean private GeneroService generoService;
    @MockitoBean private UsuarioService usuarioService;
    @MockitoBean private PasswordResetService passwordResetService;
    @MockitoBean private PasswordEncoder passwordEncoder;
    @MockitoBean private JwtService jwtService;

    @MockitoBean private UsuarioRepository usuarioRepository;
    @MockitoBean private LecturaRepository lecturaRepository;
    @MockitoBean private ResenaRepository resenaRepository;
    @MockitoBean private ClubRepository clubRepository;
    @MockitoBean private PosteoClubRepository posteoClubRepository;
    @MockitoBean private SolicitudRepository solicitudRepository;
    @MockitoBean private HistorialClubRepository historialClubRepository;

    private RequestPostProcessor asUser(int id, String username, String rol) {
        var authority = new SimpleGrantedAuthority(Roles.toAuthority(rol));
        UserPrincipal principal = new UserPrincipal(id, username, rol, List.of(authority));
        var auth = new UsernamePasswordAuthenticationToken(principal, null, List.of(authority));
        return authentication(auth);
    }

    // ==================== SOLICITUDES ====================

    @Test
    void solicitudesEndpointsEnforceRolesAndOwnership() throws Exception {
        Usuario solicitante = new Usuario();
        solicitante.setIdUsuario(10);
        Usuario adminClub = new Usuario();
        adminClub.setIdUsuario(20);
        Club club = new Club();
        club.setIdClub(5);
        club.setAdmin(adminClub);

        Solicitud sol = new Solicitud();
        sol.setIdSolicitud(77);
        sol.setUsuario(solicitante);
        sol.setClub(club);
        when(solicitudRepository.findById(77)).thenReturn(Optional.of(sol));

        SolicitudOutputDTO dto = new SolicitudOutputDTO();
        dto.setIdSolicitud(77);
        dto.setIdClub(5);
        dto.setIdUsuario(10);
        dto.setEstado("Pendiente");
        when(solicitudService.obtenerTodos()).thenReturn(List.of(dto));
        when(solicitudService.obtenerPorIdDto(77)).thenReturn(dto);
        when(solicitudService.crear(any(SolicitudInputDTO.class))).thenReturn(dto);
        when(solicitudService.actualizar(eq(77), any(SolicitudUpdateDTO.class))).thenReturn(dto);

        // Invitado -> 401
        mockMvc.perform(get("/api/solicitudes"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
        mockMvc.perform(get("/api/solicitudes/77"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/solicitudes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idClub\":5}"))
                .andExpect(status().isUnauthorized());

        // GET /api/solicitudes: solo ADMIN
        mockMvc.perform(get("/api/solicitudes").with(asUser(10, "lector", Roles.USER)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/solicitudes").with(asUser(1, "admin", Roles.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].idSolicitud").value(77));

        // GET /api/solicitudes/{id}: tercero 403; solicitante, admin club y admin global 200
        mockMvc.perform(get("/api/solicitudes/77").with(asUser(99, "tercero", Roles.USER)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/solicitudes/77").with(asUser(10, "solicitante", Roles.USER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("Pendiente"));
        mockMvc.perform(get("/api/solicitudes/77").with(asUser(20, "adminClub", Roles.USER)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/solicitudes/77").with(asUser(1, "admin", Roles.ADMIN)))
                .andExpect(status().isOk());

        // POST /api/solicitudes: ignora estado/rol enviados por cliente
        mockMvc.perform(post("/api/solicitudes")
                        .with(asUser(10, "solicitante", Roles.USER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idClub\":5,\"estado\":\"Aceptado\",\"rol\":\"admin\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("Pendiente"));

        // PUT /api/solicitudes/{id}: solo ADMIN
        mockMvc.perform(put("/api/solicitudes/77")
                        .with(asUser(20, "adminClub", Roles.USER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"Aceptado\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/solicitudes/77")
                        .with(asUser(1, "admin", Roles.ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"Aceptado\"}"))
                .andExpect(status().isOk());
    }

    // ==================== CLUBES Y POSTEOS ====================

    @Test
    void clubesAndPosteosEnforcePublicVsPrivateVisibility() throws Exception {
        ClubListadoDTO listado = new ClubListadoDTO(1, "Fantasía", "Abierto", "Fantasía", 3L, false);
        when(clubService.obtenerTodosListado()).thenReturn(List.of(listado));

        ClubDetalleDTO detallePublico = new ClubDetalleDTO();
        detallePublico.setIdClub(1);
        detallePublico.setNombreClub("Fantasía");
        detallePublico.setEsPrivado(false);
        detallePublico.setPuedeVerPosteos(true);
        when(clubService.obtenerDetalle(1)).thenReturn(detallePublico);

        PosteoClubDTO posteoDto = new PosteoClubDTO(10, "Hola club", LocalDateTime.now(), null, null);
        when(posteoClubService.obtenerTodos()).thenReturn(List.of(posteoDto));
        when(posteoClubService.obtenerPorClub(1)).thenReturn(List.of(posteoDto));
        when(posteoClubService.obtenerPorClub(2)).thenThrow(
                new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo los miembros pueden ver los posteos de un club privado.")
        );

        // GET /api/clubes -> solo ADMIN (con JSON 403 para lector y 401 para invitado)
        mockMvc.perform(get("/api/clubes"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
        mockMvc.perform(get("/api/clubes").with(asUser(10, "lector", Roles.USER)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.error").value("Forbidden"));
        mockMvc.perform(get("/api/clubes").with(asUser(1, "admin", Roles.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombre_club").value("Fantasía"));

        // GET /api/clubes/{id} -> abierto a invitado
        mockMvc.perform(get("/api/clubes/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.puedeVerPosteos").value(true));

        // GET /api/posteos -> solo ADMIN
        mockMvc.perform(get("/api/posteos"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/posteos").with(asUser(10, "lector", Roles.USER)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/posteos").with(asUser(1, "admin", Roles.ADMIN)))
                .andExpect(status().isOk());

        // GET /api/posteos/club/{idClub}: invitado ve club público, recibe 403 en club privado
        mockMvc.perform(get("/api/posteos/club/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].contenido").value("Hola club"));
        mockMvc.perform(get("/api/posteos/club/2"))
                .andExpect(status().isForbidden());

        // POST /api/posteos: invitado recibe 401
        mockMvc.perform(post("/api/posteos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idClub\":1,\"contenido\":\"Hola\"}"))
                .andExpect(status().isUnauthorized());
    }

    // ==================== HISTORIALES ====================

    @Test
    void historialesEnforceVisibilityAndNullSafeSpel() throws Exception {
        HistorialClubDTO h = new HistorialClubDTO();
        h.setIdHistorial(5);
        h.setMesAnio("2026-12");
        when(historialClubService.obtenerTodos()).thenReturn(List.of(h));
        when(historialClubService.obtenerPorClub(1)).thenReturn(List.of(h));
        when(historialClubService.obtenerPorClub(2)).thenThrow(
                new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo los miembros pueden ver el historial de un club privado.")
        );

        // GET /api/historiales -> solo ADMIN
        mockMvc.perform(get("/api/historiales"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/historiales").with(asUser(10, "lector", Roles.USER)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/historiales").with(asUser(1, "admin", Roles.ADMIN)))
                .andExpect(status().isOk());

        // GET /api/historiales/club/{id}: invitado accede a público y recibe 403 en privado
        mockMvc.perform(get("/api/historiales/club/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].mesAnio").value("2026-12"));
        mockMvc.perform(get("/api/historiales/club/2"))
                .andExpect(status().isForbidden());

        // POST /api/historiales con club/libro faltantes -> 400; con club ajeno -> 403
        mockMvc.perform(post("/api/historiales")
                        .with(asUser(10, "lector", Roles.USER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mesAnio\":\"2026-12\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/historiales")
                        .with(asUser(10, "lector", Roles.USER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idClub\":2,\"idLibro\":10,\"mesAnio\":\"2026-12\"}"))
                .andExpect(status().isForbidden());
    }

    // ==================== RESEÑAS ====================

    @Test
    void resenasEnforceAuthorOnlyEditAndHideModerationFields() throws Exception {
        Usuario autor = new Usuario();
        autor.setIdUsuario(10);
        Lectura lectura = new Lectura();
        lectura.setIdLectura(40);
        lectura.setUsuario(autor);
        Resena resena = new Resena();
        resena.setIdResena(55);
        resena.setLectura(lectura);
        when(resenaRepository.findById(55)).thenReturn(Optional.of(resena));

        ResenaOutputDTO sinModeracion = new ResenaOutputDTO();
        sinModeracion.setIdResena(55);
        sinModeracion.setContenido("Muy buen libro");
        sinModeracion.setPuntaje(4.5);
        sinModeracion.setDenunciada(null);
        sinModeracion.setMotivoDenuncia(null);

        ResenaOutputDTO conModeracion = new ResenaOutputDTO();
        conModeracion.setIdResena(55);
        conModeracion.setContenido("Muy buen libro");
        conModeracion.setPuntaje(4.5);
        conModeracion.setDenunciada(true);
        conModeracion.setMotivoDenuncia("Spoiler");

        when(resenaService.obtenerPorId(55)).thenReturn(sinModeracion);
        when(resenaService.actualizar(eq(55), any(ResenaInputDTO.class))).thenReturn(sinModeracion);
        when(resenaService.desestimarDenuncia(55)).thenReturn(conModeracion);
        doNothing().when(resenaService).eliminar(55);

        // Invitado ve reseña sin claves denunciada/motivoDenuncia en JSON
        mockMvc.perform(get("/api/resenas/55"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.denunciada").doesNotExist())
                .andExpect(jsonPath("$.motivoDenuncia").doesNotExist());

        // PUT /api/resenas/{id}: solo autor (ni admin global ni tercero pueden editarla)
        mockMvc.perform(put("/api/resenas/55")
                        .with(asUser(1, "admin", Roles.ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"puntaje\":5,\"contenido\":\"Editado por admin\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/resenas/55")
                        .with(asUser(99, "tercero", Roles.USER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"puntaje\":5,\"contenido\":\"Intruso\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/resenas/55")
                        .with(asUser(10, "autor", Roles.USER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"puntaje\":5,\"contenido\":\"Editado por autor\"}"))
                .andExpect(status().isOk());

        // DELETE /api/resenas/{id}: tercero 403; autor 204; admin global 204
        mockMvc.perform(delete("/api/resenas/55").with(asUser(99, "tercero", Roles.USER)))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/resenas/55").with(asUser(10, "autor", Roles.USER)))
                .andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/resenas/55").with(asUser(1, "admin", Roles.ADMIN)))
                .andExpect(status().isNoContent());

        // PUT /api/resenas/{id}/desestimar-denuncia: solo ADMIN
        mockMvc.perform(put("/api/resenas/55/desestimar-denuncia").with(asUser(10, "autor", Roles.USER)))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/resenas/55/desestimar-denuncia").with(asUser(1, "admin", Roles.ADMIN)))
                .andExpect(status().isOk());
    }

    // ==================== CATÁLOGO Y REGISTRO ====================

    @Test
    void catalogoFilterReturnsJson401And403AndRegisterDelegatesPhotoSafely() throws Exception {
        GeneroDTO g = new GeneroDTO(1, "Fantasía");
        when(generoService.obtenerTodosDTO()).thenReturn(List.of());
        when(generoService.crear(any(GeneroInputDTO.class))).thenReturn(g);

        mockMvc.perform(get("/api/generos"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/generos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombreGen\":\"Terror\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(post("/api/generos")
                        .with(asUser(10, "lector", Roles.USER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombreGen\":\"Terror\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.error").value("Forbidden"));

        mockMvc.perform(post("/api/generos")
                        .with(asUser(1, "admin", Roles.ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombreGen\":\"Terror\"}"))
                .andExpect(status().isCreated());

        // Register con imagen delega al servicio en vez de escribir archivos con username sin sanitizar
        Usuario nuevo = new Usuario();
        nuevo.setIdUsuario(50);
        nuevo.setUsername("../evil");
        nuevo.setRol(Roles.USER);
        nuevo.setUrlFotoPerfil("/uploads/usuarios/usuario-50-uuid.png");
        when(usuarioService.register(any(), any())).thenReturn(nuevo);
        when(jwtService.generateToken(nuevo)).thenReturn("jwt-token");
        when(jwtService.getExpirationMs()).thenReturn(3600000L);

        MockMultipartFile file = new MockMultipartFile("profileImage", "avatar.png", "image/png", new byte[]{1, 2, 3});
        mockMvc.perform(multipart("/api/auth/register")
                        .file(file)
                        .param("nombre", "Ana")
                        .param("apellido", "Lopez")
                        .param("email", "ana@example.com")
                        .param("username", "../evil")
                        .param("password", "Segura123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("jwt-token"))
                .andExpect(jsonPath("$.urlFotoPerfil").value("/uploads/usuarios/usuario-50-uuid.png"));

        verify(usuarioService).register(any(), eq(file));
    }
}

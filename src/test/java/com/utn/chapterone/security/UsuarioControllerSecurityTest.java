package com.utn.chapterone.security;

import com.utn.chapterone.config.SecurityConfig;
import com.utn.chapterone.controllers.UsuarioController;
import com.utn.chapterone.dto.usuario.UsuarioUpdateDTO;
import com.utn.chapterone.entities.Usuario;
import com.utn.chapterone.exceptions.GlobalExceptionHandler;
import com.utn.chapterone.repositories.*;
import com.utn.chapterone.services.UsuarioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UsuarioController.class)
@Import({
        UsuarioControllerSecurityTest.TestSecurityWebConfig.class,
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        AuthorizationService.class,
        GlobalExceptionHandler.class
})
class UsuarioControllerSecurityTest {

    @TestConfiguration
    @EnableWebSecurity
    static class TestSecurityWebConfig {
    }

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UsuarioService usuarioService;
    @MockitoBean
    private JwtService jwtService;
    @MockitoBean
    private UsuarioRepository usuarioRepository;
    @MockitoBean
    private LecturaRepository lecturaRepository;
    @MockitoBean
    private ResenaRepository resenaRepository;
    @MockitoBean
    private ClubRepository clubRepository;
    @MockitoBean
    private PosteoClubRepository posteoClubRepository;
    @MockitoBean
    private SolicitudRepository solicitudRepository;
    @MockitoBean
    private HistorialClubRepository historialClubRepository;

    private RequestPostProcessor asUser(int id, String username, String rol) {
        var authority = new SimpleGrantedAuthority(Roles.toAuthority(rol));
        UserPrincipal principal = new UserPrincipal(id, username, rol, List.of(authority));
        var auth = new UsernamePasswordAuthenticationToken(principal, null, List.of(authority));
        return authentication(auth);
    }

    private Usuario buildUser(int id, String username, String rol) {
        Usuario u = new Usuario();
        u.setIdUsuario(id);
        u.setNombre("Nombre");
        u.setApellido("Apellido");
        u.setEmail(username + "@example.com");
        u.setUsername(username);
        u.setRol(rol);
        return u;
    }

    @Test
    void guestCannotAccessUserEndpoints() throws Exception {
        mockMvc.perform(get("/api/usuarios"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/usuarios/1"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void readerCannotListUsersOrAccessOtherUsers() throws Exception {
        mockMvc.perform(get("/api/usuarios").with(asUser(1, "lector", Roles.USER)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/usuarios/2").with(asUser(1, "lector", Roles.USER)))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/usuarios/2")
                        .with(asUser(1, "lector", Roles.USER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Intruso\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/usuarios/2").with(asUser(1, "lector", Roles.USER)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/usuarios/2/clubes").with(asUser(1, "lector", Roles.USER)))
                .andExpect(status().isForbidden());
    }

    @Test
    void readerCanReadUpdateAndDeleteOwnProfile() throws Exception {
        Usuario own = buildUser(1, "lector", Roles.USER);
        when(usuarioService.obtenerPorId(1)).thenReturn(own);
        when(usuarioService.obtenerClubesDeUsuario(1)).thenReturn(List.of());
        when(usuarioService.actualizar(eq(1), any(UsuarioUpdateDTO.class), eq(false))).thenReturn(own);
        doNothing().when(usuarioService).eliminar(1);

        mockMvc.perform(get("/api/usuarios/1").with(asUser(1, "lector", Roles.USER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("lector"));

        mockMvc.perform(get("/api/usuarios/1/clubes").with(asUser(1, "lector", Roles.USER)))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/usuarios/1")
                        .with(asUser(1, "lector", Roles.USER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Nuevo\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/usuarios/1").with(asUser(1, "lector", Roles.USER)))
                .andExpect(status().isOk());
    }

    @Test
    void adminCanListReadUpdateAndDeleteAnyUser() throws Exception {
        Usuario admin = buildUser(1, "admin", Roles.ADMIN);
        Usuario other = buildUser(2, "lector", Roles.USER);
        when(usuarioService.obtenerTodos()).thenReturn(List.of(admin, other));
        when(usuarioService.obtenerPorId(2)).thenReturn(other);
        when(usuarioService.actualizar(eq(2), any(UsuarioUpdateDTO.class), eq(true))).thenReturn(other);
        doNothing().when(usuarioService).eliminar(2);

        mockMvc.perform(get("/api/usuarios").with(asUser(1, "admin", Roles.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        mockMvc.perform(get("/api/usuarios/2").with(asUser(1, "admin", Roles.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("lector"));

        mockMvc.perform(put("/api/usuarios/2")
                        .with(asUser(1, "admin", Roles.ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rol\":\"moderator\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/usuarios/2").with(asUser(1, "admin", Roles.ADMIN)))
                .andExpect(status().isOk());
    }
}

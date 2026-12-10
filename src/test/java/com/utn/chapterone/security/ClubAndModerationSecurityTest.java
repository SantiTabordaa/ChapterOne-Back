package com.utn.chapterone.security;

import com.utn.chapterone.config.SecurityConfig;
import com.utn.chapterone.controllers.ClubController;
import com.utn.chapterone.controllers.PosteoClubController;
import com.utn.chapterone.controllers.ResenaController;
import com.utn.chapterone.dto.PosteoClubDTO.PosteoClubDTO;
import com.utn.chapterone.dto.club.ClubDetalleDTO;
import com.utn.chapterone.dto.club.LibroMesInputDTO;
import com.utn.chapterone.entities.Club;
import com.utn.chapterone.entities.PosteoClub;
import com.utn.chapterone.entities.Usuario;
import com.utn.chapterone.exceptions.GlobalExceptionHandler;
import com.utn.chapterone.repositories.*;
import com.utn.chapterone.services.ClubService;
import com.utn.chapterone.services.PosteoClubService;
import com.utn.chapterone.services.ResenaService;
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
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({PosteoClubController.class, ResenaController.class, ClubController.class})
@Import({
        ClubAndModerationSecurityTest.TestSecurityWebConfig.class,
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        AuthorizationService.class,
        GlobalExceptionHandler.class
})
class ClubAndModerationSecurityTest {

    @TestConfiguration
    @EnableWebSecurity
    static class TestSecurityWebConfig {
    }

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean private PosteoClubService posteoClubService;
    @MockitoBean private ResenaService resenaService;
    @MockitoBean private ClubService clubService;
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

    @Test
    void denunciarPosteoRequiereAutenticacionYValidaMotivo() throws Exception {
        mockMvc.perform(post("/api/posteos/5/denunciar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\":\"Spoiler\"}"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/posteos/5/denunciar")
                        .with(asUser(20, "lector", Roles.USER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\":\"   \"}"))
                .andExpect(status().isBadRequest());

        when(posteoClubService.denunciar(5, "Spoiler")).thenReturn(new PosteoClubDTO());
        mockMvc.perform(post("/api/posteos/5/denunciar")
                        .with(asUser(20, "lector", Roles.USER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\":\"Spoiler\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void desestimarDenunciaPosteoSoloAdminGlobalOAdminDelClub() throws Exception {
        Usuario adminClub = new Usuario();
        adminClub.setIdUsuario(10);
        Club club = new Club();
        club.setIdClub(1);
        club.setAdmin(adminClub);
        PosteoClub posteo = new PosteoClub();
        posteo.setIdPosteo(5);
        posteo.setClub(club);

        when(posteoClubRepository.findById(5)).thenReturn(Optional.of(posteo));
        when(posteoClubService.desestimarDenuncia(5)).thenReturn(new PosteoClubDTO());

        mockMvc.perform(put("/api/posteos/5/desestimar-denuncia")
                        .with(asUser(99, "otro", Roles.USER)))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/posteos/5/desestimar-denuncia")
                        .with(asUser(10, "clubadmin", Roles.USER)))
                .andExpect(status().isOk());
    }

    @Test
    void listarResenasDenunciadasSoloAdminGlobal() throws Exception {
        when(resenaService.obtenerDenunciadas()).thenReturn(List.of());

        mockMvc.perform(get("/api/resenas/denunciadas")
                        .with(asUser(20, "lector", Roles.USER)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/resenas/denunciadas")
                        .with(asUser(1, "admin", Roles.ADMIN)))
                .andExpect(status().isOk());
    }

    @Test
    void establecerLibroMesSoloAdminClubOAdminGlobal() throws Exception {
        Usuario adminClub = new Usuario();
        adminClub.setIdUsuario(10);
        Club club = new Club();
        club.setIdClub(1);
        club.setAdmin(adminClub);

        when(clubRepository.findById(1)).thenReturn(Optional.of(club));
        when(clubService.establecerLibroMes(eq(1), any(LibroMesInputDTO.class)))
                .thenReturn(new ClubDetalleDTO());

        mockMvc.perform(put("/api/clubes/1/libro-mes")
                        .with(asUser(20, "lector", Roles.USER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idLibro\":55}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/clubes/1/libro-mes")
                        .with(asUser(10, "clubadmin", Roles.USER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idLibro\":55}"))
                .andExpect(status().isOk());
    }
}

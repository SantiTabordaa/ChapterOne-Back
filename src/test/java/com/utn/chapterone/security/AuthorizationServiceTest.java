package com.utn.chapterone.security;

import com.utn.chapterone.entities.*;
import com.utn.chapterone.repositories.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthorizationServiceTest {

    @Mock private UsuarioRepository usuarioRepository;
    @Mock private LecturaRepository lecturaRepository;
    @Mock private ResenaRepository resenaRepository;
    @Mock private ClubRepository clubRepository;
    @Mock private PosteoClubRepository posteoClubRepository;
    @Mock private SolicitudRepository solicitudRepository;
    @Mock private HistorialClubRepository historialClubRepository;

    @InjectMocks
    private AuthorizationService authz;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private void authenticateUser(Integer id, String username, String rol) {
        var authority = new SimpleGrantedAuthority(Roles.toAuthority(rol));
        UserPrincipal principal = new UserPrincipal(id, username, rol, List.of(authority));
        var auth = new UsernamePasswordAuthenticationToken(principal, null, List.of(authority));
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    @Test
    void testIsSelf() {
        authenticateUser(10, "juan", Roles.USER);

        assertTrue(authz.isSelf(10));
        assertFalse(authz.isSelf(20));
        assertFalse(authz.isSelf(null));
        assertFalse(authz.isAdmin());
    }

    @Test
    void testAdminBypassesIsSelf() {
        authenticateUser(1, "ana.admin", Roles.ADMIN);

        assertTrue(authz.isAdmin());
        assertTrue(authz.isSelf(1));
        assertTrue(authz.isSelf(999));
    }

    @Test
    void testOwnsLectura() {
        authenticateUser(5, "lector", Roles.USER);

        Usuario user5 = new Usuario();
        user5.setIdUsuario(5);
        Lectura lecturaPropia = new Lectura();
        lecturaPropia.setIdLectura(101);
        lecturaPropia.setUsuario(user5);

        Usuario user8 = new Usuario();
        user8.setIdUsuario(8);
        Lectura lecturaAjena = new Lectura();
        lecturaAjena.setIdLectura(102);
        lecturaAjena.setUsuario(user8);

        when(lecturaRepository.findById(101)).thenReturn(Optional.of(lecturaPropia));
        when(lecturaRepository.findById(102)).thenReturn(Optional.of(lecturaAjena));
        when(lecturaRepository.findById(999)).thenReturn(Optional.empty());

        assertTrue(authz.ownsLectura(101));
        assertFalse(authz.ownsLectura(102));
        assertFalse(authz.ownsLectura(999));
    }

    @Test
    void testIsClubAdmin() {
        authenticateUser(7, "adminClub", Roles.USER);

        Usuario admin = new Usuario();
        admin.setIdUsuario(7);
        Club clubPropio = new Club();
        clubPropio.setIdClub(1);
        clubPropio.setAdmin(admin);

        Usuario otro = new Usuario();
        otro.setIdUsuario(9);
        Club clubAjeno = new Club();
        clubAjeno.setIdClub(2);
        clubAjeno.setAdmin(otro);

        when(clubRepository.findById(1)).thenReturn(Optional.of(clubPropio));
        when(clubRepository.findById(2)).thenReturn(Optional.of(clubAjeno));

        assertTrue(authz.isClubAdmin(1));
        assertFalse(authz.isClubAdmin(2));
        assertTrue(authz.isExactClubAdmin(1));
        assertFalse(authz.isExactClubAdmin(2));

        // Admin global no es administrador de este club para gestionar solicitudes
        authenticateUser(1, "adminGlobal", Roles.ADMIN);
        assertTrue(authz.isClubAdmin(1));
        assertFalse(authz.isExactClubAdmin(1));
    }

    @Test
    void testCanDeletePosteoByAuthorOrClubAdmin() {
        authenticateUser(3, "autorPosteo", Roles.USER);

        Usuario autor = new Usuario();
        autor.setIdUsuario(3);

        Usuario adminClub = new Usuario();
        adminClub.setIdUsuario(4);

        Club club = new Club();
        club.setAdmin(adminClub);

        PosteoClub posteo = new PosteoClub();
        posteo.setIdPosteo(50);
        posteo.setUsuario(autor);
        posteo.setClub(club);

        when(posteoClubRepository.findById(50)).thenReturn(Optional.of(posteo));

        // Como autor: puede editar y borrar
        assertTrue(authz.canEditPosteo(50));
        assertTrue(authz.canDeletePosteo(50));

        // Como admin del club (pero no autor): no puede editar el texto pero SI puede borrarlo
        authenticateUser(4, "adminClub", Roles.USER);
        assertFalse(authz.canEditPosteo(50));
        assertTrue(authz.canDeletePosteo(50));

        // Como admin global (pero no autor): no puede editar el texto pero SI puede borrarlo
        authenticateUser(1, "adminGlobal", Roles.ADMIN);
        assertFalse(authz.canEditPosteo(50));
        assertTrue(authz.canDeletePosteo(50));

        // Como tercero ajeno: no puede ni editar ni borrar
        authenticateUser(99, "tercero", Roles.USER);
        assertFalse(authz.canEditPosteo(50));
        assertFalse(authz.canDeletePosteo(50));
    }

    @Test
    void testIsClubMemberYCanViewClubContent() {
        Usuario adminClub = new Usuario();
        adminClub.setIdUsuario(7);

        Club clubPrivado = new Club();
        clubPrivado.setIdClub(10);
        clubPrivado.setAdmin(adminClub);
        clubPrivado.setPrivado(true);

        Club clubPublico = new Club();
        clubPublico.setIdClub(11);
        clubPublico.setAdmin(adminClub);
        clubPublico.setPrivado(false);

        when(clubRepository.findById(10)).thenReturn(Optional.of(clubPrivado));
        when(clubRepository.findById(11)).thenReturn(Optional.of(clubPublico));
        when(solicitudRepository.esUsuarioMiembroAceptado(10, 20)).thenReturn(true);
        when(solicitudRepository.esUsuarioMiembroAceptado(10, 30)).thenReturn(false);
        when(solicitudRepository.esUsuarioMiembroAceptado(10, 1)).thenReturn(false);

        // Invitado: ve público, NO privado
        assertFalse(authz.isClubMember(10));
        assertFalse(authz.canViewClubContent(10));
        assertTrue(authz.canViewClubContent(11));

        // Admin del club: es miembro y ve privado
        authenticateUser(7, "adminClub", Roles.USER);
        assertTrue(authz.isClubMember(10));
        assertTrue(authz.canViewClubContent(10));

        // Miembro aceptado: es miembro y ve privado
        authenticateUser(20, "miembro", Roles.USER);
        assertTrue(authz.isClubMember(10));
        assertTrue(authz.canViewClubContent(10));

        // Lector no miembro: no es miembro ni ve privado
        authenticateUser(30, "externo", Roles.USER);
        assertFalse(authz.isClubMember(10));
        assertFalse(authz.canViewClubContent(10));

        // Admin global no miembro: NO figura como miembro, pero SÍ puede ver contenido privado
        authenticateUser(1, "adminGlobal", Roles.ADMIN);
        assertFalse(authz.isClubMember(10));
        assertTrue(authz.canViewClubContent(10));
    }

    @Test
    void testAnonymousAuthenticationIsRejectedWithoutQueryingDatabase() {
        var anon = new AnonymousAuthenticationToken(
                "key",
                "anonymousUser",
                List.of(new SimpleGrantedAuthority("ROLE_ANONYMOUS"))
        );
        SecurityContextHolder.getContext().setAuthentication(anon);

        assertNull(authz.currentUserId());
        assertNull(authz.currentUsername());
        assertFalse(authz.isAdmin());
        verifyNoInteractions(usuarioRepository);
    }

    @Test
    void testCanViewSolicitudAndStrictAuthorChecks() {
        Usuario solicitante = new Usuario();
        solicitante.setIdUsuario(10);
        Usuario adminClub = new Usuario();
        adminClub.setIdUsuario(20);

        Club club = new Club();
        club.setIdClub(5);
        club.setAdmin(adminClub);

        Solicitud solicitud = new Solicitud();
        solicitud.setIdSolicitud(77);
        solicitud.setUsuario(solicitante);
        solicitud.setClub(club);
        when(solicitudRepository.findById(77)).thenReturn(Optional.of(solicitud));

        // Solicitante, admin del club y admin global pueden ver la solicitud; un tercero no
        authenticateUser(10, "solicitante", Roles.USER);
        assertTrue(authz.canViewSolicitud(77));

        authenticateUser(20, "adminClub", Roles.USER);
        assertTrue(authz.canViewSolicitud(77));

        authenticateUser(1, "adminGlobal", Roles.ADMIN);
        assertTrue(authz.canViewSolicitud(77));

        authenticateUser(99, "tercero", Roles.USER);
        assertFalse(authz.canViewSolicitud(77));

        // isResenaAuthor y isLecturaOwner no hacen bypass para admin global
        Lectura lectura = new Lectura();
        lectura.setIdLectura(40);
        lectura.setUsuario(solicitante);
        Resena resena = new Resena();
        resena.setIdResena(41);
        resena.setLectura(lectura);

        when(lecturaRepository.findById(40)).thenReturn(Optional.of(lectura));
        when(resenaRepository.findById(41)).thenReturn(Optional.of(resena));

        authenticateUser(1, "adminGlobal", Roles.ADMIN);
        assertTrue(authz.ownsLectura(40));
        assertFalse(authz.isLecturaOwner(40));
        assertTrue(authz.ownsResena(41));
        assertFalse(authz.isResenaAuthor(41));

        authenticateUser(10, "solicitante", Roles.USER);
        assertTrue(authz.isLecturaOwner(40));
        assertTrue(authz.isResenaAuthor(41));
    }
}

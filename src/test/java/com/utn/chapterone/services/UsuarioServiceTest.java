package com.utn.chapterone.services;

import com.utn.chapterone.dto.usuario.UsuarioClubDTO;
import com.utn.chapterone.dto.usuario.UsuarioUpdateDTO;
import com.utn.chapterone.entities.Club;
import com.utn.chapterone.entities.Genero;
import com.utn.chapterone.entities.Lectura;
import com.utn.chapterone.entities.Usuario;
import com.utn.chapterone.exceptions.BadRequestException;
import com.utn.chapterone.exceptions.ConflictException;
import com.utn.chapterone.exceptions.ResourceNotFoundException;
import com.utn.chapterone.repositories.ClubRepository;
import com.utn.chapterone.repositories.LecturaRepository;
import com.utn.chapterone.repositories.UsuarioRepository;
import com.utn.chapterone.security.Roles;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private ClubRepository clubRepository;
    @Mock
    private LecturaRepository lecturaRepository;
    @Mock
    private ImageStorageService imageStorageService;

    private UsuarioService usuarioService;

    @BeforeEach
    void setUp() {
        usuarioService = new UsuarioService(
                usuarioRepository,
                passwordEncoder,
                clubRepository,
                lecturaRepository,
                imageStorageService
        );
    }

    private Usuario sampleUser(Integer id, String username, String email, String rol) {
        Usuario u = new Usuario();
        u.setIdUsuario(id);
        u.setNombre("Ana");
        u.setApellido("Gómez");
        u.setUsername(username);
        u.setEmail(email);
        u.setRol(rol);
        u.setUrlFotoPerfil("/uploads/usuarios/usuario-1-old.jpg");
        u.setPassword("hashed");
        return u;
    }

    @Test
    void obtenerPorId_whenMissing_throwsNotFound() {
        when(usuarioRepository.findById(99)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> usuarioService.obtenerPorId(99));
    }

    @Test
    void actualizar_validProfileChange_updatesFieldsPreservesPhotoAndHashesPassword() {
        Usuario existing = sampleUser(1, "ana", "ana@example.com", Roles.USER);
        when(usuarioRepository.findById(1)).thenReturn(Optional.of(existing));
        when(usuarioRepository.existsByEmailIgnoreCaseAndIdUsuarioNot("ana.nueva@example.com", 1)).thenReturn(false);
        when(usuarioRepository.existsByUsernameIgnoreCaseAndIdUsuarioNot("ana_nueva", 1)).thenReturn(false);
        when(passwordEncoder.encode("NuevaClave123")).thenReturn("encoded-pass");
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        UsuarioUpdateDTO dto = new UsuarioUpdateDTO();
        dto.setNombre("  Ana María ");
        dto.setApellido(" Pérez ");
        dto.setEmail(" ana.nueva@example.com ");
        dto.setUsername(" ana_nueva ");
        dto.setPassword("NuevaClave123");
        dto.setRol(Roles.ADMIN); // No admin: debe ignorarse

        Usuario updated = usuarioService.actualizar(1, dto, false);

        assertEquals("Ana María", updated.getNombre());
        assertEquals("Pérez", updated.getApellido());
        assertEquals("ana.nueva@example.com", updated.getEmail());
        assertEquals("ana_nueva", updated.getUsername());
        assertEquals("encoded-pass", updated.getPassword());
        assertEquals(Roles.USER, updated.getRol());
        assertEquals("/uploads/usuarios/usuario-1-old.jpg", updated.getUrlFotoPerfil());
    }

    @Test
    void actualizar_duplicateEmail_throwsConflict() {
        Usuario existing = sampleUser(1, "ana", "ana@example.com", Roles.USER);
        when(usuarioRepository.findById(1)).thenReturn(Optional.of(existing));
        when(usuarioRepository.existsByEmailIgnoreCaseAndIdUsuarioNot("otro@example.com", 1)).thenReturn(true);

        UsuarioUpdateDTO dto = new UsuarioUpdateDTO();
        dto.setEmail("otro@example.com");

        assertThrows(ConflictException.class, () -> usuarioService.actualizar(1, dto, false));
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void actualizar_duplicateUsername_throwsConflict() {
        Usuario existing = sampleUser(1, "ana", "ana@example.com", Roles.USER);
        when(usuarioRepository.findById(1)).thenReturn(Optional.of(existing));
        when(usuarioRepository.existsByUsernameIgnoreCaseAndIdUsuarioNot("ocupado", 1)).thenReturn(true);

        UsuarioUpdateDTO dto = new UsuarioUpdateDTO();
        dto.setUsername("ocupado");

        assertThrows(ConflictException.class, () -> usuarioService.actualizar(1, dto, false));
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void actualizar_blankNombreOrWeakPassword_throwsBadRequest() {
        Usuario existing = sampleUser(1, "ana", "ana@example.com", Roles.USER);
        when(usuarioRepository.findById(1)).thenReturn(Optional.of(existing));

        UsuarioUpdateDTO blankDto = new UsuarioUpdateDTO();
        blankDto.setNombre("   ");
        assertThrows(BadRequestException.class, () -> usuarioService.actualizar(1, blankDto, false));

        UsuarioUpdateDTO weakPassDto = new UsuarioUpdateDTO();
        weakPassDto.setPassword("debiles");
        assertThrows(BadRequestException.class, () -> usuarioService.actualizar(1, weakPassDto, false));
    }

    @Test
    void actualizar_adminCanChangeRoleButCannotDemoteLastAdmin() {
        Usuario target = sampleUser(2, "juan", "juan@example.com", Roles.USER);
        when(usuarioRepository.findById(2)).thenReturn(Optional.of(target));
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        UsuarioUpdateDTO invalidRole = new UsuarioUpdateDTO();
        invalidRole.setRol("moderator");
        assertThrows(BadRequestException.class, () -> usuarioService.actualizar(2, invalidRole, true));

        UsuarioUpdateDTO promote = new UsuarioUpdateDTO();
        promote.setRol(Roles.ADMIN);
        Usuario updated = usuarioService.actualizar(2, promote, true);
        assertEquals(Roles.ADMIN, updated.getRol());

        Usuario onlyAdmin = sampleUser(1, "admin", "admin@example.com", Roles.ADMIN);
        when(usuarioRepository.findById(1)).thenReturn(Optional.of(onlyAdmin));
        when(usuarioRepository.countByRolIgnoreCase(Roles.ADMIN)).thenReturn(1L);

        UsuarioUpdateDTO demote = new UsuarioUpdateDTO();
        demote.setRol(Roles.USER);
        assertThrows(ConflictException.class, () -> usuarioService.actualizar(1, demote, true));
    }

    @Test
    void actualizarFotoPerfil_savesNewImageAndSchedulesCleanup() {
        Usuario existing = sampleUser(3, "lucia", "lucia@example.com", Roles.USER);
        MockMultipartFile file = new MockMultipartFile("file", "avatar.png", "image/png", new byte[]{1, 2, 3});
        when(usuarioRepository.findById(3)).thenReturn(Optional.of(existing));
        when(imageStorageService.saveImage(ImageStorageService.ENTITY_USUARIOS, 3, file))
                .thenReturn("/uploads/usuarios/usuario-3-new.png");
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        Usuario saved = usuarioService.actualizarFotoPerfil(3, file);

        assertEquals("/uploads/usuarios/usuario-3-new.png", saved.getUrlFotoPerfil());
        verify(imageStorageService).scheduleCleanupAfterReplace(
                "/uploads/usuarios/usuario-1-old.jpg",
                "/uploads/usuarios/usuario-3-new.png"
        );
    }

    @Test
    void eliminar_regularUserWithLecturas_deletesLecturasUserAndSchedulesPhotoCleanup() {
        Usuario existing = sampleUser(4, "lector", "lector@example.com", Roles.USER);
        Lectura lectura = new Lectura();
        lectura.setIdLectura(10);
        when(usuarioRepository.findById(4)).thenReturn(Optional.of(existing));
        when(clubRepository.existsByAdmin_IdUsuario(4)).thenReturn(false);
        when(lecturaRepository.findByUsuario_IdUsuarioOrderByIdLecturaDesc(4)).thenReturn(List.of(lectura));

        usuarioService.eliminar(4);

        verify(lecturaRepository).deleteAll(List.of(lectura));
        verify(lecturaRepository).flush();
        verify(usuarioRepository).deletePosteosByUsuarioId(4);
        verify(usuarioRepository).deleteSolicitudesByUsuarioId(4);
        verify(usuarioRepository).deletePasswordResetTokensByUsuarioId(4);
        verify(usuarioRepository).deleteById(4);
        verify(usuarioRepository).flush();
        verify(imageStorageService).scheduleDeleteAfterCommit("/uploads/usuarios/usuario-1-old.jpg");
    }

    @Test
    void eliminar_lastAdminOrClubAdmin_throwsConflict() {
        Usuario onlyAdmin = sampleUser(1, "admin", "admin@example.com", Roles.ADMIN);
        when(usuarioRepository.findById(1)).thenReturn(Optional.of(onlyAdmin));
        when(usuarioRepository.countByRolIgnoreCase(Roles.ADMIN)).thenReturn(1L);

        assertThrows(ConflictException.class, () -> usuarioService.eliminar(1));

        Usuario clubAdmin = sampleUser(5, "owner", "owner@example.com", Roles.USER);
        when(usuarioRepository.findById(5)).thenReturn(Optional.of(clubAdmin));
        when(clubRepository.existsByAdmin_IdUsuario(5)).thenReturn(true);

        assertThrows(ConflictException.class, () -> usuarioService.eliminar(5));
        verify(usuarioRepository, never()).deleteById(any());
    }

    @Test
    void obtenerClubesDeUsuario_mapsClubAdminAndMemberFlags() {
        Usuario user = sampleUser(7, "nacho", "nacho@example.com", Roles.USER);
        Usuario otroAdmin = sampleUser(8, "santi", "santi@example.com", Roles.USER);

        Genero genero = new Genero();
        genero.setNombreGen("Fantasía");

        Club propio = new Club("Club Fantasía", "Lecturas mensuales", genero, user, true);
        propio.setIdClub(10);

        Club miembro = new Club("Club Clásicos", "Clásicos universales", genero, otroAdmin, false);
        miembro.setIdClub(20);

        when(usuarioRepository.findById(7)).thenReturn(Optional.of(user));
        when(clubRepository.findClubesDeUsuario(7)).thenReturn(List.of(propio, miembro));

        List<UsuarioClubDTO> result = usuarioService.obtenerClubesDeUsuario(7);

        assertEquals(2, result.size());
        assertEquals(10, result.get(0).getIdClub());
        assertTrue(result.get(0).isEsAdministradorClub());
        assertTrue(Boolean.TRUE.equals(result.get(0).getPrivado()));
        assertEquals("Fantasía", result.get(0).getGenero());
        assertEquals(20, result.get(1).getIdClub());
        assertFalse(result.get(1).isEsAdministradorClub());
    }
}

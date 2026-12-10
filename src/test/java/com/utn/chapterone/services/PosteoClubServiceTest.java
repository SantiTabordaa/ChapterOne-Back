package com.utn.chapterone.services;

import com.utn.chapterone.dto.PosteoClubDTO.PosteoClubDTO;
import com.utn.chapterone.dto.PosteoClubDTO.PosteoClubInputDTO;
import com.utn.chapterone.entities.Club;
import com.utn.chapterone.entities.PosteoClub;
import com.utn.chapterone.entities.Usuario;
import com.utn.chapterone.exceptions.ResourceNotFoundException;
import com.utn.chapterone.repositories.ClubRepository;
import com.utn.chapterone.repositories.PosteoClubRepository;
import com.utn.chapterone.repositories.UsuarioRepository;
import com.utn.chapterone.security.AuthorizationService;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PosteoClubServiceTest {

    @Mock private PosteoClubRepository posteoClubRepository;
    @Mock private UsuarioRepository usuarioRepository;
    @Mock private ClubRepository clubRepository;
    @Mock private AuthorizationService authz;
    @Mock private ClubNotificationService clubNotificationService;

    @InjectMocks
    private PosteoClubService posteoClubService;

    private Usuario miembro;
    private Club club;

    @BeforeEach
    void setUp() {
        miembro = new Usuario();
        miembro.setIdUsuario(20);
        miembro.setNombre("Mateo");
        miembro.setApellido("Pérez");
        miembro.setUsername("mateo.lector");
        miembro.setEmail("mateo.privado@example.com");
        miembro.setPassword("secret-hash");
        miembro.setRol("user");

        club = new Club();
        club.setIdClub(1);
        club.setNombreClub("Club Fantasía");
    }

    @Test
    void miembroPuedePublicarPosteoYDevuelveDtoSinDatosPrivados() {
        when(authz.currentUserId()).thenReturn(20);
        when(clubRepository.findById(1)).thenReturn(Optional.of(club));
        when(authz.isClubMember(1)).thenReturn(true);
        when(usuarioRepository.findById(20)).thenReturn(Optional.of(miembro));
        when(posteoClubRepository.save(any(PosteoClub.class))).thenAnswer(inv -> {
            PosteoClub p = inv.getArgument(0);
            p.setIdPosteo(42);
            return p;
        });

        PosteoClubDTO dto = posteoClubService.crear(new PosteoClubInputDTO(1, "  ¡Gran capítulo 3!  "));

        assertEquals(42, dto.getIdPosteo());
        assertEquals("¡Gran capítulo 3!", dto.getContenido());
        assertNotNull(dto.getFechaHoraCreacion());
        assertNull(dto.getFechaModificado());
        assertNotNull(dto.getUsuario());
        assertEquals("mateo.lector", dto.getUsuario().getUsername());

        String json = new ObjectMapper().writeValueAsString(dto);
        assertFalse(json.contains("mateo.privado@example.com"));
        assertFalse(json.contains("\"email\""));
        assertFalse(json.contains("\"password\""));
        assertFalse(json.contains("\"rol\""));
        verify(clubNotificationService).notificarNuevoPosteo(eq(club), eq(miembro), any(PosteoClub.class));
    }

    @Test
    void noMiembroYAdminGlobalNoMiembroSonRechazadosCon403() {
        when(authz.currentUserId()).thenReturn(99);
        when(clubRepository.findById(1)).thenReturn(Optional.of(club));
        when(authz.isClubMember(1)).thenReturn(false);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> posteoClubService.crear(new PosteoClubInputDTO(1, "Hola"))
        );
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
        verify(posteoClubRepository, never()).save(any());
        verify(authz, never()).isAdmin();
        verifyNoInteractions(clubNotificationService);
    }

    @Test
    void contenidoVacioOMuyLargoDevuelve400() {
        when(authz.currentUserId()).thenReturn(20);

        ResponseStatusException vacio = assertThrows(
                ResponseStatusException.class,
                () -> posteoClubService.crear(new PosteoClubInputDTO(1, "   "))
        );
        assertEquals(HttpStatus.BAD_REQUEST, vacio.getStatusCode());

        String largo = "a".repeat(501);
        ResponseStatusException excedido = assertThrows(
                ResponseStatusException.class,
                () -> posteoClubService.crear(new PosteoClubInputDTO(1, largo))
        );
        assertEquals(HttpStatus.BAD_REQUEST, excedido.getStatusCode());
    }

    @Test
    void clubInexistenteLanzaNotFound() {
        when(authz.currentUserId()).thenReturn(20);
        when(clubRepository.findById(999)).thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> posteoClubService.crear(new PosteoClubInputDTO(999, "Hola"))
        );
    }

    @Test
    void actualizarPosteoModificaContenidoYDevuelveDtoSeguro() {
        PosteoClub existente = new PosteoClub();
        existente.setIdPosteo(42);
        existente.setClub(club);
        existente.setUsuario(miembro);
        existente.setContenido("Texto original");

        when(posteoClubRepository.findById(42)).thenReturn(Optional.of(existente));
        when(posteoClubRepository.save(any(PosteoClub.class))).thenAnswer(inv -> inv.getArgument(0));

        PosteoClubDTO dto = posteoClubService.actualizar(42, new PosteoClubInputDTO(null, "  Texto editado  "));

        assertEquals(42, dto.getIdPosteo());
        assertEquals("Texto editado", dto.getContenido());
        assertNotNull(dto.getFechaModificado());
        assertEquals("mateo.lector", dto.getUsuario().getUsername());

        String json = new ObjectMapper().writeValueAsString(dto);
        assertFalse(json.contains("mateo.privado@example.com"));
        assertFalse(json.contains("\"email\""));
        assertFalse(json.contains("\"password\""));
        assertFalse(json.contains("\"rol\""));
    }

    @Test
    void actualizarPosteoConContenidoVacioDevuelve400() {
        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> posteoClubService.actualizar(42, new PosteoClubInputDTO(null, "   "))
        );
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verify(posteoClubRepository, never()).save(any());
    }

    @Test
    void inputDtoValidaContenidoObligatorioYMaximo500Caracteres() {
        Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

        Set<ConstraintViolation<PosteoClubInputDTO>> vacio =
                validator.validate(new PosteoClubInputDTO(1, "   "));
        assertFalse(vacio.isEmpty());

        Set<ConstraintViolation<PosteoClubInputDTO>> excedido =
                validator.validate(new PosteoClubInputDTO(1, "x".repeat(501)));
        assertFalse(excedido.isEmpty());

        Set<ConstraintViolation<PosteoClubInputDTO>> valido =
                validator.validate(new PosteoClubInputDTO(null, "Posteo válido"));
        assertTrue(valido.isEmpty());
    }

    @Test
    void denunciarPosteoAjenoMarcaDenunciadoYOcultaMotivoALector() {
        PosteoClub posteo = new PosteoClub();
        posteo.setIdPosteo(50);
        posteo.setClub(club);
        posteo.setUsuario(miembro);
        posteo.setContenido("Posteo con spoiler");

        when(authz.currentUserId()).thenReturn(99);
        when(posteoClubRepository.findById(50)).thenReturn(Optional.of(posteo));
        when(authz.isAdmin()).thenReturn(false);
        when(authz.isClubMember(1)).thenReturn(true);
        when(authz.isExactClubAdmin(1)).thenReturn(false);
        when(posteoClubRepository.save(any(PosteoClub.class))).thenAnswer(inv -> inv.getArgument(0));

        PosteoClubDTO dto = posteoClubService.denunciar(50, "Spoilers sin aviso");

        assertTrue(posteo.getDenunciado());
        assertEquals("Spoilers sin aviso", posteo.getMotivoDenuncia());
        assertNull(dto.getDenunciado());
        assertNull(dto.getMotivoDenuncia());
    }

    @Test
    void denunciarPropioPosteoDevuelve400() {
        PosteoClub posteo = new PosteoClub();
        posteo.setIdPosteo(51);
        posteo.setClub(club);
        posteo.setUsuario(miembro);

        when(authz.currentUserId()).thenReturn(miembro.getIdUsuario());
        when(posteoClubRepository.findById(51)).thenReturn(Optional.of(posteo));
        when(authz.isAdmin()).thenReturn(false);
        when(authz.isClubMember(1)).thenReturn(true);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> posteoClubService.denunciar(51, "Spam")
        );
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verify(posteoClubRepository, never()).save(any());
    }

    @Test
    void denunciarPosteoSinSerMiembroDevuelve403() {
        PosteoClub posteo = new PosteoClub();
        posteo.setIdPosteo(52);
        posteo.setClub(club);
        posteo.setUsuario(miembro);

        when(authz.currentUserId()).thenReturn(999);
        when(posteoClubRepository.findById(52)).thenReturn(Optional.of(posteo));
        when(authz.isAdmin()).thenReturn(false);
        when(authz.isClubMember(1)).thenReturn(false);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> posteoClubService.denunciar(52, "Spam")
        );
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    }

    @Test
    void obtenerDenunciadosParaClubAdminExponeMotivoYParaNoAdminDevuelve403() {
        PosteoClub denunciado = new PosteoClub();
        denunciado.setIdPosteo(60);
        denunciado.setClub(club);
        denunciado.setUsuario(miembro);
        denunciado.setContenido("Contenido reportado");
        denunciado.setDenunciado(true);
        denunciado.setMotivoDenuncia("Lenguaje ofensivo");

        when(clubRepository.findById(1)).thenReturn(Optional.of(club));
        when(authz.isClubAdmin(1)).thenReturn(false);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> posteoClubService.obtenerDenunciados(1)
        );
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());

        when(authz.isClubAdmin(1)).thenReturn(true);
        when(authz.isExactClubAdmin(1)).thenReturn(true);
        when(posteoClubRepository.findByClubIdClubAndDenunciadoTrueOrderByFechaHoraCreacionDescIdPosteoDesc(1))
                .thenReturn(List.of(denunciado));

        List<PosteoClubDTO> resultado = posteoClubService.obtenerDenunciados(1);
        assertEquals(1, resultado.size());
        assertTrue(resultado.get(0).getDenunciado());
        assertEquals("Lenguaje ofensivo", resultado.get(0).getMotivoDenuncia());
    }

    @Test
    void desestimarDenunciaLimpiaEstadoYMotivo() {
        PosteoClub posteo = new PosteoClub();
        posteo.setIdPosteo(70);
        posteo.setClub(club);
        posteo.setUsuario(miembro);
        posteo.setContenido("Posteo válido");
        posteo.setDenunciado(true);
        posteo.setMotivoDenuncia("Falsa alarma");

        when(posteoClubRepository.findById(70)).thenReturn(Optional.of(posteo));
        when(posteoClubRepository.save(any(PosteoClub.class))).thenAnswer(inv -> inv.getArgument(0));
        when(authz.isAdmin()).thenReturn(true);

        PosteoClubDTO dto = posteoClubService.desestimarDenuncia(70);

        assertFalse(posteo.getDenunciado());
        assertNull(posteo.getMotivoDenuncia());
        assertFalse(dto.getDenunciado());
        assertNull(dto.getMotivoDenuncia());
    }

    @Test
    void denunciarPosteoConMotivoVacioDevuelve400() {
        PosteoClub posteo = new PosteoClub();
        posteo.setIdPosteo(71);
        posteo.setClub(club);
        posteo.setUsuario(miembro);

        when(authz.currentUserId()).thenReturn(99);
        when(posteoClubRepository.findById(71)).thenReturn(Optional.of(posteo));
        when(authz.isAdmin()).thenReturn(false);
        when(authz.isClubMember(1)).thenReturn(true);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> posteoClubService.denunciar(71, "   ")
        );
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verify(posteoClubRepository, never()).save(any());
    }

    @Test
    void denunciarPosteoYaDenunciadoDevuelve409() {
        PosteoClub posteo = new PosteoClub();
        posteo.setIdPosteo(72);
        posteo.setClub(club);
        posteo.setUsuario(miembro);
        posteo.setDenunciado(true);
        posteo.setMotivoDenuncia("Motivo previo");

        when(authz.currentUserId()).thenReturn(99);
        when(posteoClubRepository.findById(72)).thenReturn(Optional.of(posteo));
        when(authz.isAdmin()).thenReturn(false);
        when(authz.isClubMember(1)).thenReturn(true);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> posteoClubService.denunciar(72, "Otro motivo")
        );
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        assertEquals("Motivo previo", posteo.getMotivoDenuncia());
        verify(posteoClubRepository, never()).save(any());
    }

    @Test
    void obtenerPorClubPermiteLecturaEnClubPublicoYRechazaPrivadoSinAcceso() {
        when(clubRepository.findById(1)).thenReturn(Optional.of(club));
        when(authz.canViewClubContent(1)).thenReturn(true);
        when(posteoClubRepository.findByClubIdClubOrderByFechaHoraCreacionDescIdPosteoDesc(1))
                .thenReturn(java.util.List.of());

        assertTrue(posteoClubService.obtenerPorClub(1).isEmpty());

        Club clubPrivado = new Club();
        clubPrivado.setIdClub(2);
        clubPrivado.setPrivado(true);
        when(clubRepository.findById(2)).thenReturn(Optional.of(clubPrivado));
        when(authz.canViewClubContent(2)).thenReturn(false);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> posteoClubService.obtenerPorClub(2)
        );
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    }
}

package com.utn.chapterone.services;

import com.utn.chapterone.dto.PosteoClubDTO.PosteoClubDTO;
import com.utn.chapterone.dto.PosteoClubDTO.PosteoClubInputDTO;
import com.utn.chapterone.dto.usuario.UsuarioResumenDTO;
import com.utn.chapterone.entities.Club;
import com.utn.chapterone.entities.PosteoClub;
import com.utn.chapterone.entities.Usuario;
import com.utn.chapterone.exceptions.ResourceNotFoundException;
import com.utn.chapterone.repositories.ClubRepository;
import com.utn.chapterone.repositories.PosteoClubRepository;
import com.utn.chapterone.repositories.UsuarioRepository;
import com.utn.chapterone.security.AuthorizationService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class PosteoClubService {

    public static final int MAX_CONTENIDO_LENGTH = 500;

    private final PosteoClubRepository posteoClubRepository;
    private final UsuarioRepository usuarioRepository;
    private final ClubRepository clubRepository;
    private final AuthorizationService authz;
    private final ClubNotificationService clubNotificationService;

    public PosteoClubService(
            PosteoClubRepository posteoClubRepository,
            UsuarioRepository usuarioRepository,
            ClubRepository clubRepository,
            AuthorizationService authz,
            ClubNotificationService clubNotificationService
    ) {
        this.posteoClubRepository = posteoClubRepository;
        this.usuarioRepository = usuarioRepository;
        this.clubRepository = clubRepository;
        this.authz = authz;
        this.clubNotificationService = clubNotificationService;
    }

    @Transactional(readOnly = true)
    public List<PosteoClubDTO> obtenerTodos() {
        return posteoClubRepository.findAll().stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    public PosteoClub obtenerPorId(Integer id) {
        return posteoClubRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Posteo no encontrado"));
    }

    @Transactional(readOnly = true)
    public PosteoClubDTO obtenerPorIdDto(Integer id) {
        PosteoClub posteo = obtenerPorId(id);
        Integer idClub = posteo.getClub() != null ? posteo.getClub().getIdClub() : null;
        if (idClub != null) {
            verificarPermisoLectura(idClub);
        } else if (!authz.isAdmin()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "No tienes permisos suficientes para ver este posteo."
            );
        }
        return toDto(posteo);
    }

    @Transactional(readOnly = true)
    public List<PosteoClubDTO> obtenerPorClub(Integer idClub) {
        clubRepository.findById(idClub)
                .orElseThrow(() -> new ResourceNotFoundException("Club no encontrado"));

        verificarPermisoLectura(idClub);

        return posteoClubRepository.findByClubIdClubOrderByFechaHoraCreacionDescIdPosteoDesc(idClub).stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    private void verificarPermisoLectura(Integer idClub) {
        if (!authz.canViewClubContent(idClub)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Solo los miembros pueden ver los posteos de un club privado."
            );
        }
    }

    @Transactional
    public PosteoClubDTO crear(PosteoClubInputDTO dto) {
        Integer uid = authz.currentUserId();
        if (uid == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Debes iniciar sesión para publicar un posteo.");
        }
        if (dto == null || dto.getIdClub() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Debe especificar el club (idClub).");
        }

        String contenido = validarContenido(dto.getContenido());

        Club club = clubRepository.findById(dto.getIdClub())
                .orElseThrow(() -> new ResourceNotFoundException("Club no encontrado"));

        if (!authz.isClubMember(club.getIdClub())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Solo los miembros y el administrador del club pueden publicar posteos."
            );
        }

        Usuario usuario = usuarioRepository.findById(uid)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado"));

        PosteoClub posteo = new PosteoClub();
        posteo.setClub(club);
        posteo.setUsuario(usuario);
        posteo.setContenido(contenido);
        posteo.setFechaHoraCreacion(LocalDateTime.now());

        PosteoClub guardado = posteoClubRepository.save(posteo);
        clubNotificationService.notificarNuevoPosteo(club, usuario, guardado);
        return toDto(guardado);
    }

    @Transactional
    public PosteoClubDTO actualizar(Integer id, PosteoClubInputDTO dto) {
        if (dto == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Los datos del posteo son obligatorios.");
        }
        String contenido = validarContenido(dto.getContenido());
        PosteoClub posteo = obtenerPorId(id);
        posteo.setContenido(contenido);
        posteo.setFechaModificado(LocalDateTime.now());

        PosteoClub guardado = posteoClubRepository.save(posteo);
        return toDto(guardado);
    }

    private String validarContenido(String raw) {
        String contenido = raw != null ? raw.trim() : "";
        if (contenido.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El contenido del posteo no puede estar vacío.");
        }
        if (contenido.length() > MAX_CONTENIDO_LENGTH) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El posteo no puede superar los " + MAX_CONTENIDO_LENGTH + " caracteres."
            );
        }
        return contenido;
    }

    @Transactional(readOnly = true)
    public List<PosteoClubDTO> obtenerDenunciados(Integer idClub) {
        if (idClub != null) {
            clubRepository.findById(idClub)
                    .orElseThrow(() -> new ResourceNotFoundException("Club no encontrado"));
            if (!authz.isClubAdmin(idClub)) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "No tienes permisos para moderar los posteos de este club."
                );
            }
            return posteoClubRepository
                    .findByClubIdClubAndDenunciadoTrueOrderByFechaHoraCreacionDescIdPosteoDesc(idClub)
                    .stream()
                    .map(this::toDto)
                    .collect(Collectors.toList());
        }

        if (!authz.isAdmin()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Solo un administrador puede listar todos los posteos denunciados."
            );
        }
        return posteoClubRepository.findByDenunciadoTrueOrderByFechaHoraCreacionDescIdPosteoDesc().stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    @Transactional
    public PosteoClubDTO denunciar(Integer id, String motivo) {
        Integer uid = authz.currentUserId();
        if (uid == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Debes iniciar sesión para denunciar un posteo."
            );
        }

        PosteoClub posteo = obtenerPorId(id);
        Integer idClub = posteo.getClub() != null ? posteo.getClub().getIdClub() : null;
        if (idClub != null && !authz.isAdmin() && !authz.isClubMember(idClub)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Solo los miembros del club pueden denunciar este posteo."
            );
        }

        if (posteo.getUsuario() != null && uid.equals(posteo.getUsuario().getIdUsuario())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "No puedes denunciar tu propio posteo."
            );
        }

        if (Boolean.TRUE.equals(posteo.getDenunciado())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Este posteo ya fue denunciado y está pendiente de revisión."
            );
        }

        String motivoNormalizado = motivo != null ? motivo.trim() : "";
        if (motivoNormalizado.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El motivo de denuncia es obligatorio."
            );
        }
        if (motivoNormalizado.length() > MAX_CONTENIDO_LENGTH) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El motivo de denuncia no puede superar los " + MAX_CONTENIDO_LENGTH + " caracteres."
            );
        }

        posteo.setDenunciado(true);
        posteo.setMotivoDenuncia(motivoNormalizado);

        PosteoClub guardado = posteoClubRepository.save(posteo);
        return toDto(guardado);
    }

    @Transactional
    public PosteoClubDTO desestimarDenuncia(Integer id) {
        PosteoClub posteo = obtenerPorId(id);
        posteo.setDenunciado(false);
        posteo.setMotivoDenuncia(null);

        PosteoClub guardado = posteoClubRepository.save(posteo);
        return toDto(guardado);
    }

    public void eliminar(Integer id) {
        PosteoClub posteo = obtenerPorId(id);
        posteoClubRepository.delete(posteo);
    }

    public PosteoClubDTO toDto(PosteoClub posteo) {
        PosteoClubDTO dto = new PosteoClubDTO(
                posteo.getIdPosteo(),
                posteo.getContenido(),
                posteo.getFechaHoraCreacion(),
                posteo.getFechaModificado(),
                posteo.getUsuario() != null ? new UsuarioResumenDTO(posteo.getUsuario()) : null
        );

        Integer idClub = posteo.getClub() != null ? posteo.getClub().getIdClub() : null;
        dto.setIdClub(idClub);
        dto.setNombreClub(posteo.getClub() != null ? posteo.getClub().getNombreClub() : null);

        boolean puedeVerModeracion = authz != null
                && (authz.isAdmin() || (idClub != null && authz.isExactClubAdmin(idClub)));
        if (puedeVerModeracion) {
            dto.setDenunciado(Boolean.TRUE.equals(posteo.getDenunciado()));
            dto.setMotivoDenuncia(posteo.getMotivoDenuncia());
        } else {
            dto.setDenunciado(null);
            dto.setMotivoDenuncia(null);
        }

        return dto;
    }
}

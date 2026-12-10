package com.utn.chapterone.services;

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
import jakarta.transaction.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.sql.Date;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class SolicitudService {

    public static final String ESTADO_PENDIENTE = "Pendiente";
    public static final String ESTADO_ACEPTADO = "Aceptado";
    public static final String ESTADO_RECHAZADO = "Rechazado";
    public static final String ROL_MIEMBRO = "miembro";

    private final SolicitudRepository solicitudRepository;
    private final UsuarioRepository usuarioRepository;
    private final ClubRepository clubRepository;
    private final AuthorizationService authz;

    public SolicitudService(
            SolicitudRepository solicitudRepository,
            UsuarioRepository usuarioRepository,
            ClubRepository clubRepository,
            AuthorizationService authz
    ) {
        this.solicitudRepository = solicitudRepository;
        this.usuarioRepository = usuarioRepository;
        this.clubRepository = clubRepository;
        this.authz = authz;
    }

    public List<Solicitud> obtenerTodos() {
        return solicitudRepository.findAll();
    }

    public Solicitud obtenerPorId(Integer id) {
        return solicitudRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Solicitud no encontrada"));
    }

    @Transactional
    public Optional<SolicitudOutputDTO> obtenerMiSolicitudPorClub(Integer idClub) {
        Integer uid = authz.currentUserId();
        if (uid == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no autenticado");
        }
        return solicitudRepository
                .findTopByUsuario_IdUsuarioAndClub_IdClubOrderByIdSolicitudDesc(uid, idClub)
                .map(this::toOutputDTO);
    }

    @Transactional
    public List<SolicitudPendienteDTO> obtenerPendientesPorClub(Integer idClub) {
        if (!clubRepository.existsById(idClub)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Club no encontrado");
        }
        return solicitudRepository.findPendientesPorClub(idClub).stream()
                .map(this::toPendienteDTO)
                .toList();
    }

    @Transactional
    public SolicitudOutputDTO aceptar(Integer id) {
        Solicitud solicitud = obtenerParaGestionConBloqueo(id);
        validarEstadoPendiente(solicitud);

        solicitud.setEstado(ESTADO_ACEPTADO);
        solicitud.setRol(ROL_MIEMBRO);
        solicitud.setFechaUnion(Date.valueOf(LocalDate.now()));

        return toOutputDTO(solicitudRepository.save(solicitud));
    }

    @Transactional
    public SolicitudOutputDTO rechazar(Integer id) {
        Solicitud solicitud = obtenerParaGestionConBloqueo(id);
        validarEstadoPendiente(solicitud);

        solicitud.setEstado(ESTADO_RECHAZADO);
        solicitud.setRol(null);
        solicitud.setFechaUnion(null);

        return toOutputDTO(solicitudRepository.save(solicitud));
    }

    private Solicitud obtenerParaGestionConBloqueo(Integer id) {
        Solicitud solicitud = solicitudRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Solicitud no encontrada"));
        Integer idClub = solicitud.getClub() != null ? solicitud.getClub().getIdClub() : null;
        if (idClub == null || !authz.isExactClubAdmin(idClub)) {
            throw new AccessDeniedException("No tienes permisos suficientes para realizar esta acción.");
        }
        return solicitud;
    }

    @Transactional
    public SolicitudOutputDTO crear(SolicitudInputDTO dto) {
        Integer uid = authz.currentUserId();
        if (uid == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no autenticado");
        }
        if (dto == null || dto.getIdClub() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Debe especificar el club (idClub)");
        }

        Usuario usuario = usuarioRepository.findById(uid)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));

        Club club = clubRepository.findById(dto.getIdClub())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Club no encontrado"));

        if (club.getAdmin() != null && uid.equals(club.getAdmin().getIdUsuario())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ya sos administrador de este club");
        }

        Optional<Solicitud> existenteOpt = solicitudRepository
                .findTopByUsuario_IdUsuarioAndClub_IdClubOrderByIdSolicitudDesc(uid, club.getIdClub());

        Solicitud solicitud;
        if (existenteOpt.isPresent()) {
            Solicitud existente = existenteOpt.get();
            if (ESTADO_ACEPTADO.equalsIgnoreCase(existente.getEstado())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya sos miembro de este club");
            }
            if (ESTADO_PENDIENTE.equalsIgnoreCase(existente.getEstado())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya tenés una solicitud pendiente para este club");
            }
            // Reutiliza la fila previa (p. ej. si estaba en Rechazado) en lugar de duplicar
            solicitud = existente;
        } else {
            solicitud = new Solicitud();
            solicitud.setUsuario(usuario);
            solicitud.setClub(club);
        }

        Date hoy = Date.valueOf(LocalDate.now());
        solicitud.setFechaSolicitud(hoy);

        boolean esPrivado = Boolean.TRUE.equals(club.getPrivado());
        if (esPrivado) {
            solicitud.setEstado(ESTADO_PENDIENTE);
            solicitud.setRol(null);
            solicitud.setFechaUnion(null);
        } else {
            solicitud.setEstado(ESTADO_ACEPTADO);
            solicitud.setRol(ROL_MIEMBRO);
            solicitud.setFechaUnion(hoy);
        }

        Solicitud guardada = solicitudRepository.save(solicitud);
        return toOutputDTO(guardada);
    }

    public Solicitud actualizar(Integer id, Solicitud solicitudActualizada) {
        Solicitud solicitud = obtenerPorId(id);

        solicitud.setEstado(normalizarEstado(solicitudActualizada.getEstado()));
        solicitud.setFechaSolicitud(solicitudActualizada.getFechaSolicitud());
        solicitud.setFechaUnion(solicitudActualizada.getFechaUnion());
        solicitud.setRol(solicitudActualizada.getRol());

        if (authz.isAdmin()) {
            if (solicitudActualizada.getUsuario() != null) {
                solicitud.setUsuario(solicitudActualizada.getUsuario());
            }
            if (solicitudActualizada.getClub() != null) {
                solicitud.setClub(solicitudActualizada.getClub());
            }
        }

        return solicitudRepository.save(solicitud);
    }

    public void eliminar(Integer id) {
        Solicitud solicitud = obtenerPorId(id);
        solicitudRepository.delete(solicitud);
    }

    public SolicitudOutputDTO toOutputDTO(Solicitud solicitud) {
        SolicitudOutputDTO dto = new SolicitudOutputDTO();
        dto.setIdSolicitud(solicitud.getIdSolicitud());
        if (solicitud.getClub() != null) {
            dto.setIdClub(solicitud.getClub().getIdClub());
        }
        if (solicitud.getUsuario() != null) {
            dto.setIdUsuario(solicitud.getUsuario().getIdUsuario());
        }
        dto.setEstado(normalizarEstado(solicitud.getEstado()));
        dto.setRol(solicitud.getRol());
        dto.setFechaSolicitud(solicitud.getFechaSolicitud());
        dto.setFechaUnion(solicitud.getFechaUnion());
        return dto;
    }

    public SolicitudPendienteDTO toPendienteDTO(Solicitud solicitud) {
        SolicitudPendienteDTO dto = new SolicitudPendienteDTO();
        dto.setIdSolicitud(solicitud.getIdSolicitud());
        if (solicitud.getClub() != null) {
            dto.setIdClub(solicitud.getClub().getIdClub());
        }
        dto.setEstado(normalizarEstado(solicitud.getEstado()));
        dto.setFechaSolicitud(solicitud.getFechaSolicitud());
        dto.poblarDesde(solicitud.getUsuario());
        return dto;
    }

    private void validarEstadoPendiente(Solicitud solicitud) {
        String estadoNormalizado = normalizarEstado(solicitud.getEstado());
        if (!ESTADO_PENDIENTE.equals(estadoNormalizado)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La solicitud ya fue procesada y no está pendiente"
            );
        }
    }

    private String normalizarEstado(String estado) {
        if (estado == null) {
            return null;
        }
        if (ESTADO_PENDIENTE.equalsIgnoreCase(estado.trim())) {
            return ESTADO_PENDIENTE;
        }
        if (ESTADO_ACEPTADO.equalsIgnoreCase(estado.trim())) {
            return ESTADO_ACEPTADO;
        }
        if (ESTADO_RECHAZADO.equalsIgnoreCase(estado.trim())) {
            return ESTADO_RECHAZADO;
        }
        return estado;
    }
}

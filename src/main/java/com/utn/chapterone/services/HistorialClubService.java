package com.utn.chapterone.services;

import com.utn.chapterone.dto.club.HistorialClubDTO;
import com.utn.chapterone.dto.club.HistorialClubInputDTO;
import com.utn.chapterone.entities.Club;
import com.utn.chapterone.entities.HistorialClub;
import com.utn.chapterone.entities.Libro;
import com.utn.chapterone.exceptions.BadRequestException;
import com.utn.chapterone.exceptions.ConflictException;
import com.utn.chapterone.repositories.ClubRepository;
import com.utn.chapterone.repositories.HistorialClubRepository;
import com.utn.chapterone.repositories.LibroRepository;
import com.utn.chapterone.security.AuthorizationService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Objects;

@Service
public class HistorialClubService {

    private static final String MES_ANIO_REGEX = "\\d{4}-(0[1-9]|1[0-2])";

    private final HistorialClubRepository historialRepo;
    private final ClubRepository clubRepo;
    private final LibroRepository libroRepo;
    private final AuthorizationService authz;

    public HistorialClubService(
            HistorialClubRepository historialRepo,
            ClubRepository clubRepo,
            LibroRepository libroRepo,
            AuthorizationService authz
    ) {
        this.historialRepo = historialRepo;
        this.clubRepo = clubRepo;
        this.libroRepo = libroRepo;
        this.authz = authz;
    }

    @Transactional(readOnly = true)
    public List<HistorialClubDTO> obtenerTodos() {
        return historialRepo.findAll().stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public HistorialClubDTO obtenerPorId(Integer id) {
        HistorialClub h = obtenerEntidadPorId(id);
        Integer idClub = h.getClub() != null ? h.getClub().getIdClub() : null;
        if (idClub == null ? !authz.isAdmin() : !authz.canViewClubContent(idClub)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Solo los miembros pueden ver el historial de un club privado."
            );
        }
        return toDto(h);
    }

    @Transactional(readOnly = true)
    public List<HistorialClubDTO> obtenerPorClub(Integer clubId) {
        clubRepo.findById(clubId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Club no encontrado"));
        if (!authz.canViewClubContent(clubId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Solo los miembros pueden ver el historial de un club privado."
            );
        }
        return historialRepo.findByClubIdClub(clubId).stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<HistorialClubDTO> obtenerPorLibro(Integer libroId) {
        return historialRepo.findByLibroIdLibro(libroId).stream()
                .filter(h -> {
                    Integer idClub = h.getClub() != null ? h.getClub().getIdClub() : null;
                    return idClub == null ? authz.isAdmin() : authz.canViewClubContent(idClub);
                })
                .map(this::toDto)
                .toList();
    }

    @Transactional
    public HistorialClubDTO crear(HistorialClubInputDTO dto) {
        if (dto == null || dto.getIdClub() == null) {
            throw new BadRequestException("Debe especificar un club válido");
        }
        if (dto.getIdLibro() == null) {
            throw new BadRequestException("Debe especificar un libro válido");
        }
        String mesAnio = validarMesAnio(dto.getMesAnio());

        Club club = clubRepo.findById(dto.getIdClub())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Club no encontrado"));
        Libro libro = libroRepo.findById(dto.getIdLibro())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Libro no encontrado"));

        validarPeriodoDisponible(club.getIdClub(), mesAnio, null);

        HistorialClub historial = new HistorialClub(club, libro, mesAnio);
        return toDto(historialRepo.save(historial));
    }

    @Transactional
    public HistorialClubDTO actualizar(Integer id, HistorialClubInputDTO dto) {
        HistorialClub h = obtenerEntidadPorId(id);
        if (dto == null) {
            throw new BadRequestException("Los datos del historial son obligatorios.");
        }
        Integer clubActualId = h.getClub() != null ? h.getClub().getIdClub() : null;
        if (dto.getIdClub() != null && !Objects.equals(dto.getIdClub(), clubActualId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "No se puede reasignar el historial a otro club."
            );
        }

        String mesAnio = validarMesAnio(dto.getMesAnio());
        validarPeriodoDisponible(clubActualId, mesAnio, h.getIdHistorial());

        h.setMesAnio(mesAnio);
        if (dto.getIdLibro() != null) {
            Libro libro = libroRepo.findById(dto.getIdLibro())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Libro no encontrado"));
            h.setLibro(libro);
        }

        return toDto(historialRepo.save(h));
    }

    public void eliminar(Integer id) {
        HistorialClub h = obtenerEntidadPorId(id);
        historialRepo.delete(h);
    }

    private void validarPeriodoDisponible(Integer idClub, String mesAnio, Integer excludeHistorialId) {
        if (idClub == null) {
            return;
        }
        historialRepo.findFirstByClubIdClubAndMesAnioOrderByIdHistorialDesc(idClub, mesAnio)
                .filter(existente -> excludeHistorialId == null
                        || !Objects.equals(existente.getIdHistorial(), excludeHistorialId))
                .ifPresent(existente -> {
                    throw new ConflictException("Ya existe un historial para este club en el período " + mesAnio + ".");
                });
    }

    private String validarMesAnio(String raw) {
        String mesAnio = raw != null ? raw.trim() : "";
        if (!mesAnio.matches(MES_ANIO_REGEX)) {
            throw new BadRequestException("El formato de mes y año debe ser YYYY-MM");
        }
        return mesAnio;
    }

    private HistorialClub obtenerEntidadPorId(Integer id) {
        return historialRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Historial no encontrado"));
    }

    private HistorialClubDTO toDto(HistorialClub h) {
        return new HistorialClubDTO(
                h.getIdHistorial(),
                h.getClub() != null ? h.getClub().getIdClub() : null,
                h.getClub() != null ? h.getClub().getNombreClub() : null,
                h.getLibro() != null ? h.getLibro().getIdLibro() : null,
                h.getLibro() != null ? h.getLibro().getTitulo() : null,
                h.getMesAnio()
        );
    }
}

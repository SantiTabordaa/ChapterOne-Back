package com.utn.chapterone.services;

import com.utn.chapterone.entities.HistorialClub;
import com.utn.chapterone.repositories.ClubRepository;
import com.utn.chapterone.repositories.HistorialClubRepository;
import com.utn.chapterone.repositories.LibroRepository;
import com.utn.chapterone.security.AuthorizationService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Objects;

@Service
public class HistorialClubService {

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

    public List<HistorialClub> obtenerTodos() {
        return historialRepo.findAll();
    }

    public HistorialClub obtenerPorId(Integer id) {
        HistorialClub h = obtenerEntidadPorId(id);
        Integer idClub = h.getClub() != null ? h.getClub().getIdClub() : null;
        if (idClub == null ? !authz.isAdmin() : !authz.canViewClubContent(idClub)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Solo los miembros pueden ver el historial de un club privado."
            );
        }
        return h;
    }

    public List<HistorialClub> obtenerPorClub(Integer clubId) {
        clubRepo.findById(clubId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Club no encontrado"));
        if (!authz.canViewClubContent(clubId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Solo los miembros pueden ver el historial de un club privado."
            );
        }
        return historialRepo.findByClubIdClub(clubId);
    }

    public List<HistorialClub> obtenerPorLibro(Integer libroId) {
        return historialRepo.findByLibroIdLibro(libroId).stream()
                .filter(h -> {
                    Integer idClub = h.getClub() != null ? h.getClub().getIdClub() : null;
                    return idClub == null ? authz.isAdmin() : authz.canViewClubContent(idClub);
                })
                .toList();
    }

    public HistorialClub crear(HistorialClub h) {
        if (h.getClub() == null || h.getClub().getIdClub() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Debe especificar un club válido");
        }
        if (h.getLibro() == null || h.getLibro().getIdLibro() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Debe especificar un libro válido");
        }
        clubRepo.findById(h.getClub().getIdClub())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Club no encontrado"));
        libroRepo.findById(h.getLibro().getIdLibro())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Libro no encontrado"));
        return historialRepo.save(h);
    }

    public HistorialClub actualizar(Integer id, HistorialClub actualizado) {
        HistorialClub h = obtenerEntidadPorId(id);
        if (actualizado.getClub() != null
                && actualizado.getClub().getIdClub() != null
                && (h.getClub() == null || !Objects.equals(actualizado.getClub().getIdClub(), h.getClub().getIdClub()))) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "No se puede reasignar el historial a otro club."
            );
        }
        h.setMesAnio(actualizado.getMesAnio());
        if (actualizado.getLibro() != null) {
            h.setLibro(actualizado.getLibro());
        }
        return historialRepo.save(h);
    }

    public void eliminar(Integer id) {
        HistorialClub h = obtenerEntidadPorId(id);
        historialRepo.delete(h);
    }

    private HistorialClub obtenerEntidadPorId(Integer id) {
        return historialRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Historial no encontrado"));
    }
}

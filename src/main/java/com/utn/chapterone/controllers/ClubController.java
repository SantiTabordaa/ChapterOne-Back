package com.utn.chapterone.controllers;

import com.utn.chapterone.dto.club.ClubDetalleDTO;
import com.utn.chapterone.dto.club.ClubListadoDTO;
import com.utn.chapterone.dto.club.MiembroClubDTO;
import com.utn.chapterone.dto.resena.ResenaOutputDTO;
import com.utn.chapterone.entities.Club;
import com.utn.chapterone.services.ClubService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/clubes")
public class ClubController {

    private final ClubService clubService;

    public ClubController(ClubService clubService) {
        this.clubService = clubService;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<ClubListadoDTO> obtenerTodos() {
        return clubService.obtenerTodosListado();
    }

    @GetMapping("/listado")
    public List<ClubListadoDTO> obtenerTodosListado() {
        return clubService.obtenerTodosListado();
    }

    @GetMapping("/{id}")
    public ClubDetalleDTO obtenerDetalle(@PathVariable Integer id) {
        return clubService.obtenerDetalle(id);
    }

    @GetMapping("/{id}/libro-mes/resenas")
    public List<ResenaOutputDTO> obtenerResenasLibroMes(@PathVariable Integer id) {
        return clubService.obtenerResenasLibroMes(id);
    }

    @GetMapping("/{id}/miembros")
    public List<MiembroClubDTO> obtenerMiembros(@PathVariable Integer id) {
        return clubService.obtenerMiembros(id);
    }

    @PostMapping
    public Club crear(@RequestBody Club club) {
        return clubService.crear(club);
    }

    @PutMapping("/{id}")
    @PreAuthorize("@authz.isClubAdmin(#id)")
    public Club actualizar(@PathVariable Integer id, @RequestBody Club club) {
        return clubService.actualizar(id, club);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@authz.isClubAdmin(#id)")
    public void eliminar(@PathVariable Integer id) {
        clubService.eliminar(id);
    }

    @DeleteMapping("/{id}/miembros/{idUsuario}")
    @PreAuthorize("@authz.isClubAdmin(#id) or @authz.isSelf(#idUsuario)")
    public ResponseEntity<Void> eliminarMiembro(
            @PathVariable Integer id,
            @PathVariable Integer idUsuario
    ) {
        clubService.eliminarMiembro(id, idUsuario);
        return ResponseEntity.noContent().build();
    }
}

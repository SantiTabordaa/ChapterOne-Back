package com.utn.chapterone.controllers;

import com.utn.chapterone.dto.club.ClubDetalleDTO;
import com.utn.chapterone.dto.club.ClubInputDTO;
import com.utn.chapterone.dto.club.ClubListadoDTO;
import com.utn.chapterone.dto.club.LibroMesInputDTO;
import com.utn.chapterone.dto.club.MiembroClubDTO;
import com.utn.chapterone.dto.resena.ResenaOutputDTO;
import com.utn.chapterone.entities.Club;
import com.utn.chapterone.services.ClubService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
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
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ClubDetalleDTO> crear(@Valid @RequestBody ClubInputDTO clubInput) {
        return ResponseEntity.status(HttpStatus.CREATED).body(clubService.crear(clubInput));
    }

    @PutMapping("/{id}")
    @PreAuthorize("@authz.isClubAdmin(#id)")
    public ClubDetalleDTO actualizar(@PathVariable Integer id, @Valid @RequestBody ClubInputDTO clubInput) {
        return clubService.actualizar(id, clubInput);
    }

    @PutMapping("/{id}/libro-mes")
    @PreAuthorize("@authz.isClubAdmin(#id)")
    public ClubDetalleDTO establecerLibroMes(
            @PathVariable Integer id,
            @Valid @RequestBody LibroMesInputDTO input
    ) {
        return clubService.establecerLibroMes(id, input);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@authz.isClubAdmin(#id)")
    public ResponseEntity<Void> eliminar(@PathVariable Integer id) {
        clubService.eliminar(id);
        return ResponseEntity.noContent().build();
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

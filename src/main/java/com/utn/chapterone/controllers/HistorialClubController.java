package com.utn.chapterone.controllers;

import com.utn.chapterone.dto.club.HistorialClubDTO;
import com.utn.chapterone.dto.club.HistorialClubInputDTO;
import com.utn.chapterone.services.HistorialClubService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/historiales")
public class HistorialClubController {

    private final HistorialClubService service;

    public HistorialClubController(HistorialClubService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<HistorialClubDTO> all() {
        return service.obtenerTodos();
    }

    @GetMapping("/{id}")
    public HistorialClubDTO get(@PathVariable Integer id) {
        return service.obtenerPorId(id);
    }

    @GetMapping("/club/{clubId}")
    public List<HistorialClubDTO> byClub(@PathVariable Integer clubId) {
        return service.obtenerPorClub(clubId);
    }

    @GetMapping("/libro/{libroId}")
    public List<HistorialClubDTO> byLibro(@PathVariable Integer libroId) {
        return service.obtenerPorLibro(libroId);
    }

    @PostMapping
    @PreAuthorize("@authz.isClubAdmin(#dto.idClub)")
    public ResponseEntity<HistorialClubDTO> crear(@Valid @RequestBody HistorialClubInputDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.crear(dto));
    }

    @PutMapping("/{id}")
    @PreAuthorize("@authz.canManageHistorial(#id)")
    public HistorialClubDTO actualizar(
            @PathVariable Integer id,
            @Valid @RequestBody HistorialClubInputDTO dto
    ) {
        return service.actualizar(id, dto);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@authz.canManageHistorial(#id)")
    public String eliminar(@PathVariable Integer id) {
        service.eliminar(id);
        return "Historial eliminado";
    }
}

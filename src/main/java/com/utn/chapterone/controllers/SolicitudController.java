package com.utn.chapterone.controllers;

import com.utn.chapterone.dto.solicitud.SolicitudInputDTO;
import com.utn.chapterone.dto.solicitud.SolicitudOutputDTO;
import com.utn.chapterone.dto.solicitud.SolicitudPendienteDTO;
import com.utn.chapterone.dto.solicitud.SolicitudUpdateDTO;
import com.utn.chapterone.services.SolicitudService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/solicitudes")
public class SolicitudController {

    private final SolicitudService solicitudService;

    public SolicitudController(SolicitudService solicitudService) {
        this.solicitudService = solicitudService;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<SolicitudOutputDTO> obtenerTodos() {
        return solicitudService.obtenerTodos();
    }

    @GetMapping("/club/{idClub}")
    public ResponseEntity<SolicitudOutputDTO> obtenerMiSolicitudPorClub(@PathVariable Integer idClub) {
        return solicitudService.obtenerMiSolicitudPorClub(idClub)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @GetMapping("/club/{idClub}/pendientes")
    @PreAuthorize("@authz.isExactClubAdmin(#idClub)")
    public List<SolicitudPendienteDTO> obtenerPendientesPorClub(@PathVariable Integer idClub) {
        return solicitudService.obtenerPendientesPorClub(idClub);
    }

    @PatchMapping("/{id}/aceptar")
    @PreAuthorize("isAuthenticated()")
    public SolicitudOutputDTO aceptar(@PathVariable Integer id) {
        return solicitudService.aceptar(id);
    }

    @PatchMapping("/{id}/rechazar")
    @PreAuthorize("isAuthenticated()")
    public SolicitudOutputDTO rechazar(@PathVariable Integer id) {
        return solicitudService.rechazar(id);
    }

    @GetMapping("/{id}")
    @PreAuthorize("@authz.canViewSolicitud(#id)")
    public SolicitudOutputDTO obtenerPorId(@PathVariable Integer id) {
        return solicitudService.obtenerPorIdDto(id);
    }

    @PostMapping
    public ResponseEntity<SolicitudOutputDTO> crear(@RequestBody SolicitudInputDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(solicitudService.crear(dto));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public SolicitudOutputDTO actualizar(@PathVariable Integer id, @Valid @RequestBody SolicitudUpdateDTO dto) {
        return solicitudService.actualizar(id, dto);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@authz.canDeleteSolicitud(#id)")
    public String eliminar(@PathVariable Integer id) {
        solicitudService.eliminar(id);
        return "Solicitud eliminada correctamente :)";
    }
}

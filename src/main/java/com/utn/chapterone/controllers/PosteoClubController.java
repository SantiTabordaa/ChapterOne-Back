package com.utn.chapterone.controllers;

import com.utn.chapterone.dto.PosteoClubDTO.DenunciaInputDTO;
import com.utn.chapterone.dto.PosteoClubDTO.PosteoClubDTO;
import com.utn.chapterone.dto.PosteoClubDTO.PosteoClubInputDTO;
import com.utn.chapterone.services.PosteoClubService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/posteos")
public class PosteoClubController {

    private final PosteoClubService posteoClubService;

    public PosteoClubController(PosteoClubService posteoClubService) {
        this.posteoClubService = posteoClubService;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<PosteoClubDTO> obtenerTodos() {
        return posteoClubService.obtenerTodos();
    }

    @GetMapping("/club/{idClub}")
    public List<PosteoClubDTO> obtenerPorClub(@PathVariable Integer idClub) {
        return posteoClubService.obtenerPorClub(idClub);
    }

    @GetMapping("/denunciados")
    @PreAuthorize("isAuthenticated()")
    public List<PosteoClubDTO> obtenerDenunciados(@RequestParam(required = false) Integer idClub) {
        return posteoClubService.obtenerDenunciados(idClub);
    }

    @GetMapping("/{id}")
    public PosteoClubDTO obtenerPorId(@PathVariable Integer id) {
        return posteoClubService.obtenerPorIdDto(id);
    }

    @PostMapping
    public ResponseEntity<PosteoClubDTO> crear(@Valid @RequestBody PosteoClubInputDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(posteoClubService.crear(dto));
    }

    @PutMapping("/{id}")
    @PreAuthorize("@authz.canEditPosteo(#id)")
    public PosteoClubDTO actualizar(@PathVariable Integer id, @Valid @RequestBody PosteoClubInputDTO dto) {
        return posteoClubService.actualizar(id, dto);
    }

    @PostMapping("/{id}/denunciar")
    @PreAuthorize("isAuthenticated()")
    public PosteoClubDTO denunciar(
            @PathVariable Integer id,
            @Valid @RequestBody DenunciaInputDTO body
    ) {
        return posteoClubService.denunciar(id, body.getMotivo());
    }

    @PutMapping("/{id}/desestimar-denuncia")
    @PreAuthorize("@authz.canModeratePosteo(#id)")
    public PosteoClubDTO desestimarDenuncia(@PathVariable Integer id) {
        return posteoClubService.desestimarDenuncia(id);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@authz.canDeletePosteo(#id)")
    public String eliminar(@PathVariable Integer id) {
        posteoClubService.eliminar(id);
        return "Posteo eliminado correctamente";
    }
}

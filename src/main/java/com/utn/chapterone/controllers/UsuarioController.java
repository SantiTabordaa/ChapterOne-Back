package com.utn.chapterone.controllers;

import com.utn.chapterone.dto.usuario.UsuarioClubDTO;
import com.utn.chapterone.dto.usuario.UsuarioPublicoDTO;
import com.utn.chapterone.dto.usuario.UsuarioUpdateDTO;
import com.utn.chapterone.security.AuthorizationService;
import com.utn.chapterone.services.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final UsuarioService usuarioService;
    private final AuthorizationService authz;

    public UsuarioController(UsuarioService usuarioService, AuthorizationService authz) {
        this.usuarioService = usuarioService;
        this.authz = authz;
    }

    @GetMapping("")
    @PreAuthorize("hasRole('ADMIN')")
    public List<UsuarioPublicoDTO> getAll() {
        return usuarioService.obtenerTodos().stream()
                .map(UsuarioPublicoDTO::new)
                .toList();
    }

    @GetMapping("/{id}")
    @PreAuthorize("@authz.isSelf(#id)")
    public UsuarioPublicoDTO getById(@PathVariable Integer id) {
        return new UsuarioPublicoDTO(usuarioService.obtenerPorId(id));
    }

    @GetMapping("/{id}/clubes")
    @PreAuthorize("@authz.isSelf(#id)")
    public List<UsuarioClubDTO> getClubes(@PathVariable Integer id) {
        return usuarioService.obtenerClubesDeUsuario(id);
    }

    @PutMapping("/{id}")
    @PreAuthorize("@authz.isSelf(#id)")
    public UsuarioPublicoDTO update(@PathVariable Integer id, @Valid @RequestBody UsuarioUpdateDTO dto) {
        return new UsuarioPublicoDTO(usuarioService.actualizar(id, dto, authz.isAdmin()));
    }

    @PostMapping(value = "/{id}/foto", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("@authz.isSelf(#id)")
    public UsuarioPublicoDTO uploadFoto(@PathVariable Integer id, @RequestParam("file") MultipartFile file) {
        return new UsuarioPublicoDTO(usuarioService.actualizarFotoPerfil(id, file));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@authz.isSelf(#id)")
    public void delete(@PathVariable Integer id) {
        usuarioService.eliminar(id);
    }
}

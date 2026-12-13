package com.utn.chapterone.controllers;

import com.utn.chapterone.dto.autor.AutorDetalleDto;
import com.utn.chapterone.dto.autor.AutorInputDTO;
import com.utn.chapterone.dto.autor.AutorListadoDto;
import com.utn.chapterone.services.AutorService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/autores")
public class AutorController {

    private final AutorService autorService;

    public AutorController(AutorService autorService) {
        this.autorService = autorService;
    }

    @GetMapping
    public List<AutorListadoDto> obtenerTodos() {
        return autorService.obtenerListado();
    }

    @GetMapping("/listado")
    public List<AutorListadoDto> obtenerListado() {
        return autorService.obtenerListado();
    }

    @GetMapping("/{id}")
    public AutorDetalleDto obtenerPorId(@PathVariable Integer id) {
        return autorService.obtenerPorId(id);
    }

    @PostMapping
    public ResponseEntity<AutorDetalleDto> crear(@Valid @RequestBody AutorInputDTO autor) {
        return ResponseEntity.status(HttpStatus.CREATED).body(autorService.crear(autor));
    }

    @PutMapping("/{id}")
    public AutorDetalleDto actualizar(@PathVariable Integer id, @Valid @RequestBody AutorInputDTO autor) {
        return autorService.actualizar(id, autor);
    }

    @PostMapping(value = "/{id}/foto", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<AutorDetalleDto> subirFoto(
            @PathVariable Integer id,
            @RequestParam("file") MultipartFile file
    ) {
        return ResponseEntity.ok(autorService.actualizarFoto(id, file));
    }

    @DeleteMapping("/{id}")
    public String eliminar(@PathVariable Integer id) {
        autorService.eliminar(id);
        return "Autor eliminado correctamente";
    }
}

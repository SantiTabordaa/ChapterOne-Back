package com.utn.chapterone.controllers;

import com.utn.chapterone.dto.Libro.LibroInputDTO;
import com.utn.chapterone.dto.Libro.LibroOutputDTO;
import com.utn.chapterone.services.LibroService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/libros")
public class LibroController {

    private final LibroService libroService;

    public LibroController(LibroService libroService) {
        this.libroService = libroService;
    }

    @GetMapping("")
    public ResponseEntity<List<LibroOutputDTO>> getAll(
            @RequestParam(required = false) Integer generoId,
            @RequestParam(required = false) String genero,
            @RequestParam(required = false) String q
    ) {
        return ResponseEntity.ok(libroService.buscar(generoId, genero, q));
    }

    @GetMapping("/recomendados")
    public ResponseEntity<List<LibroOutputDTO>> getRecomendados(
            @RequestParam(defaultValue = "5") int limite
    ) {
        return ResponseEntity.ok(libroService.obtenerRecomendados(limite));
    }

    @GetMapping("/{id}")
    public ResponseEntity<LibroOutputDTO> getById(@PathVariable Integer id) {
        return ResponseEntity.ok(libroService.getById(id));
    }

    @PostMapping("")
    public ResponseEntity<LibroOutputDTO> save(@RequestBody LibroInputDTO libroInputDTO) {
        return ResponseEntity.status(HttpStatus.CREATED).body(libroService.save(libroInputDTO));
    }

    @PutMapping("/{id}")
    public ResponseEntity<LibroOutputDTO> update(@PathVariable Integer id, @RequestBody LibroInputDTO libroInputDTO) {
        return ResponseEntity.ok(libroService.update(id, libroInputDTO));
    }

    @PostMapping(value = "/{id}/portada", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<LibroOutputDTO> subirPortada(
            @PathVariable Integer id,
            @RequestParam("file") MultipartFile file
    ) {
        return ResponseEntity.ok(libroService.actualizarPortada(id, file));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Integer id) {
        libroService.delete(id);
        return ResponseEntity.noContent().build();
    }
}

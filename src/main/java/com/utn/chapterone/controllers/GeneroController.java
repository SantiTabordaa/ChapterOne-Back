package com.utn.chapterone.controllers;

import com.utn.chapterone.dto.genero.GeneroDTO;
import com.utn.chapterone.dto.genero.GeneroInputDTO;
import com.utn.chapterone.services.GeneroService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/generos")
public class GeneroController {

    private final GeneroService generoService;

    public GeneroController(GeneroService generoService) {
        this.generoService = generoService;
    }

    @GetMapping
    public List<GeneroDTO> obtenerTodos() {
        return generoService.obtenerTodosDTO();
    }

    @GetMapping("/{id}")
    public GeneroDTO obtenerPorId(@PathVariable Integer id) {
        return generoService.obtenerPorId(id);
    }

    @PostMapping
    public ResponseEntity<GeneroDTO> crear(@Valid @RequestBody GeneroInputDTO genero) {
        return ResponseEntity.status(HttpStatus.CREATED).body(generoService.crear(genero));
    }

    @PutMapping("/{id}")
    public GeneroDTO actualizar(@PathVariable Integer id, @Valid @RequestBody GeneroInputDTO genero) {
        return generoService.actualizar(id, genero);
    }

    @DeleteMapping("/{id}")
    public String eliminar(@PathVariable Integer id) {
        generoService.eliminarGenero(id);
        return "Género eliminado correctamente";
    }
}

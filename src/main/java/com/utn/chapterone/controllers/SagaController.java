package com.utn.chapterone.controllers;

import com.utn.chapterone.dto.saga.SagaDTO;
import com.utn.chapterone.dto.saga.SagaInputDTO;
import com.utn.chapterone.services.SagaService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/sagas")
public class SagaController {

    private final SagaService sagaService;

    public SagaController(SagaService sagaService) {
        this.sagaService = sagaService;
    }

    @GetMapping
    public List<SagaDTO> obtenerTodos() {
        return sagaService.obtenerTodos();
    }

    @GetMapping("/{id}")
    public SagaDTO obtenerPorId(@PathVariable Integer id) {
        return sagaService.obtenerPorId(id);
    }

    @PostMapping
    public ResponseEntity<SagaDTO> crear(@Valid @RequestBody SagaInputDTO saga) {
        return ResponseEntity.status(HttpStatus.CREATED).body(sagaService.crear(saga));
    }

    @PutMapping("/{id}")
    public SagaDTO actualizar(@PathVariable Integer id, @Valid @RequestBody SagaInputDTO saga) {
        return sagaService.actualizar(id, saga);
    }

    @DeleteMapping("/{id}")
    public String eliminar(@PathVariable Integer id) {
        sagaService.eliminar(id);
        return "Saga eliminada correctamente";
    }
}

package com.utn.chapterone.services;

import com.utn.chapterone.entities.Saga;
import com.utn.chapterone.exceptions.BadRequestException;
import com.utn.chapterone.exceptions.ConflictException;
import com.utn.chapterone.exceptions.ResourceNotFoundException;
import com.utn.chapterone.repositories.LibroRepository;
import com.utn.chapterone.repositories.SagaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SagaService {

    private final SagaRepository sagaRepository;
    private final LibroRepository libroRepository;

    public SagaService(SagaRepository sagaRepository, LibroRepository libroRepository) {
        this.sagaRepository = sagaRepository;
        this.libroRepository = libroRepository;
    }

    public List<Saga> obtenerTodos() {
        return sagaRepository.findAll();
    }

    public Saga obtenerPorId(Integer id) {
        return sagaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Saga no encontrada"));
    }

    public Saga crear(Saga saga) {
        String nombre = validarNombre(saga != null ? saga.getNombre() : null);
        if (sagaRepository.findByNombreIgnoreCase(nombre).isPresent()) {
            throw new ConflictException("Ya existe una saga con el nombre \"" + nombre + "\".");
        }
        saga.setNombre(nombre);
        return sagaRepository.save(saga);
    }

    public Saga actualizar(Integer id, Saga sagaActualizada) {
        Saga saga = sagaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Saga no encontrada"));

        String nombre = validarNombre(sagaActualizada != null ? sagaActualizada.getNombre() : null);
        sagaRepository.findByNombreIgnoreCase(nombre)
                .filter(existente -> existente.getIdSaga() != saga.getIdSaga())
                .ifPresent(existente -> {
                    throw new ConflictException("Ya existe una saga con el nombre \"" + nombre + "\".");
                });

        saga.setNombre(nombre);
        return sagaRepository.save(saga);
    }

    @Transactional
    public void eliminar(Integer id) {
        sagaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Saga no encontrada"));

        if (libroRepository.existsBySaga_IdSaga(id)) {
            throw new BadRequestException("No se puede eliminar una saga que tiene libros asociados.");
        }

        sagaRepository.deleteById(id);
    }

    private String validarNombre(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            throw new BadRequestException("El nombre de la saga es obligatorio.");
        }
        return nombre.trim();
    }
}

package com.utn.chapterone.services;

import com.utn.chapterone.dto.saga.SagaDTO;
import com.utn.chapterone.dto.saga.SagaInputDTO;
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

    public List<SagaDTO> obtenerTodos() {
        return sagaRepository.findAll().stream()
                .map(this::toDto)
                .toList();
    }

    public SagaDTO obtenerPorId(Integer id) {
        Saga saga = sagaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Saga no encontrada"));
        return toDto(saga);
    }

    public SagaDTO crear(SagaInputDTO input) {
        String nombre = ServiceValidationHelper.requireNonBlank(
                input != null ? input.getNombre() : null,
                "El nombre de la saga es obligatorio."
        );
        ServiceValidationHelper.ensureUniqueName(
                sagaRepository.findByNombreIgnoreCase(nombre),
                Saga::getIdSaga,
                null,
                "Ya existe una saga con el nombre \"" + nombre + "\"."
        );
        Saga saga = new Saga();
        saga.setNombre(nombre);
        return toDto(sagaRepository.save(saga));
    }

    public SagaDTO actualizar(Integer id, SagaInputDTO input) {
        Saga saga = sagaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Saga no encontrada"));

        String nombre = ServiceValidationHelper.requireNonBlank(
                input != null ? input.getNombre() : null,
                "El nombre de la saga es obligatorio."
        );
        ServiceValidationHelper.ensureUniqueName(
                sagaRepository.findByNombreIgnoreCase(nombre),
                Saga::getIdSaga,
                saga.getIdSaga(),
                "Ya existe una saga con el nombre \"" + nombre + "\"."
        );

        saga.setNombre(nombre);
        return toDto(sagaRepository.save(saga));
    }

    @Transactional
    public void eliminar(Integer id) {
        sagaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Saga no encontrada"));

        if (libroRepository.existsBySaga_IdSaga(id)) {
            throw new ConflictException("No se puede eliminar una saga que tiene libros asociados.");
        }

        sagaRepository.deleteById(id);
    }

    private SagaDTO toDto(Saga saga) {
        return new SagaDTO(saga.getIdSaga(), saga.getNombre());
    }
}

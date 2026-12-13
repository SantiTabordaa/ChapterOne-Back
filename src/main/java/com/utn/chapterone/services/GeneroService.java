package com.utn.chapterone.services;

import com.utn.chapterone.dto.genero.GeneroDTO;
import com.utn.chapterone.dto.genero.GeneroInputDTO;
import com.utn.chapterone.entities.Genero;
import com.utn.chapterone.exceptions.BadRequestException;
import com.utn.chapterone.exceptions.ConflictException;
import com.utn.chapterone.exceptions.ResourceNotFoundException;
import com.utn.chapterone.repositories.GeneroRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

@Service
public class GeneroService {

    private final GeneroRepository generoRepository;

    public GeneroService(GeneroRepository generoRepository) {
        this.generoRepository = generoRepository;
    }

    public List<GeneroDTO> obtenerTodosDTO() {
        return generoRepository.findAll().stream()
                .map(this::toDto)
                .toList();
    }

    public GeneroDTO obtenerPorId(Integer id) {
        Genero genero = generoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Género no encontrado"));
        return toDto(genero);
    }

    public GeneroDTO crear(GeneroInputDTO input) {
        String nombre = ServiceValidationHelper.requireNonBlank(
                input != null ? input.getNombreGen() : null,
                "El nombre del género es obligatorio."
        );
        ServiceValidationHelper.ensureUniqueName(
                generoRepository.findByNombreGenIgnoreCase(nombre),
                Genero::getIdGenero,
                null,
                "Ya existe un género con el nombre \"" + nombre + "\"."
        );
        Genero genero = new Genero();
        genero.setNombreGen(nombre);
        return toDto(generoRepository.save(genero));
    }

    public GeneroDTO actualizar(Integer id, GeneroInputDTO input) {
        Genero genero = generoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Género no encontrado"));

        String nombre = ServiceValidationHelper.requireNonBlank(
                input != null ? input.getNombreGen() : null,
                "El nombre del género es obligatorio."
        );
        ServiceValidationHelper.ensureUniqueName(
                generoRepository.findByNombreGenIgnoreCase(nombre),
                Genero::getIdGenero,
                genero.getIdGenero(),
                "Ya existe un género con el nombre \"" + nombre + "\"."
        );

        genero.setNombreGen(nombre);
        return toDto(generoRepository.save(genero));
    }

    @Transactional
    public void eliminarGenero(Integer idGenero) {
        Genero genero = generoRepository.findById(idGenero)
                .orElseThrow(() -> new ResourceNotFoundException("Género no encontrado"));

        if (genero.getClubes() != null && !genero.getClubes().isEmpty()) {
            throw new ConflictException("No se puede eliminar un género que tiene clubes asociados.");
        }
        if (genero.getLibros() != null && !genero.getLibros().isEmpty()) {
            throw new ConflictException("No se puede eliminar un género que tiene libros asociados.");
        }

        generoRepository.deleteById(idGenero);
    }

    private GeneroDTO toDto(Genero g) {
        return new GeneroDTO(g.getIdGenero(), g.getNombreGen());
    }
}

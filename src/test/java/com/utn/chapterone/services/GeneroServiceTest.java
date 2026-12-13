package com.utn.chapterone.services;

import com.utn.chapterone.dto.genero.GeneroDTO;
import com.utn.chapterone.dto.genero.GeneroInputDTO;
import com.utn.chapterone.entities.Club;
import com.utn.chapterone.entities.Genero;
import com.utn.chapterone.entities.Libro;
import com.utn.chapterone.exceptions.BadRequestException;
import com.utn.chapterone.exceptions.ConflictException;
import com.utn.chapterone.repositories.GeneroRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GeneroServiceTest {

    @Mock
    private GeneroRepository generoRepository;

    @InjectMocks
    private GeneroService generoService;

    @Test
    void crear_validNombre_trimsAndSaves() {
        when(generoRepository.findByNombreGenIgnoreCase("Ciencia Ficción")).thenReturn(Optional.empty());
        when(generoRepository.save(any(Genero.class))).thenAnswer(inv -> {
            Genero g = inv.getArgument(0);
            g.setIdGenero(5);
            return g;
        });

        GeneroDTO created = generoService.crear(new GeneroInputDTO("  Ciencia Ficción  "));

        assertEquals(5, created.getIdGenero());
        assertEquals("Ciencia Ficción", created.getNombreGen());
    }

    @Test
    void crear_blankNombre_throwsBadRequest() {
        assertThrows(BadRequestException.class, () -> generoService.crear(new GeneroInputDTO("  ")));
        verify(generoRepository, never()).save(any());
    }

    @Test
    void crear_duplicateNombre_throwsConflict() {
        Genero existente = new Genero();
        existente.setIdGenero(1);
        existente.setNombreGen("Fantasía");
        when(generoRepository.findByNombreGenIgnoreCase("Fantasía")).thenReturn(Optional.of(existente));

        assertThrows(ConflictException.class, () -> generoService.crear(new GeneroInputDTO("Fantasía")));
        verify(generoRepository, never()).save(any());
    }

    @Test
    void eliminarGenero_conClubesOLibros_throwsConflict() {
        Genero conClub = new Genero();
        conClub.setIdGenero(2);
        conClub.setClubes(List.of(new Club()));
        when(generoRepository.findById(2)).thenReturn(Optional.of(conClub));

        assertThrows(ConflictException.class, () -> generoService.eliminarGenero(2));

        Genero conLibro = new Genero();
        conLibro.setIdGenero(3);
        conLibro.setLibros(List.of(new Libro()));
        when(generoRepository.findById(3)).thenReturn(Optional.of(conLibro));

        assertThrows(ConflictException.class, () -> generoService.eliminarGenero(3));
        verify(generoRepository, never()).deleteById(any());
    }
}

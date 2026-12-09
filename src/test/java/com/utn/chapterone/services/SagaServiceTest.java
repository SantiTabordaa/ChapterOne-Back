package com.utn.chapterone.services;

import com.utn.chapterone.entities.Saga;
import com.utn.chapterone.exceptions.BadRequestException;
import com.utn.chapterone.exceptions.ConflictException;
import com.utn.chapterone.repositories.LibroRepository;
import com.utn.chapterone.repositories.SagaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SagaServiceTest {

    @Mock
    private SagaRepository sagaRepository;

    @Mock
    private LibroRepository libroRepository;

    @InjectMocks
    private SagaService sagaService;

    @Test
    void crear_validNombre_trimsAndSaves() {
        Saga input = new Saga(0, "  Fundación  ");
        when(sagaRepository.findByNombreIgnoreCase("Fundación")).thenReturn(Optional.empty());
        when(sagaRepository.save(input)).thenReturn(input);

        Saga created = sagaService.crear(input);

        assertEquals("Fundación", created.getNombre());
        verify(sagaRepository).save(input);
    }

    @Test
    void crear_blankNombre_throwsBadRequest() {
        assertThrows(BadRequestException.class, () -> sagaService.crear(new Saga(0, "   ")));
        verify(sagaRepository, never()).save(any());
    }

    @Test
    void crear_duplicateNombre_throwsConflict() {
        when(sagaRepository.findByNombreIgnoreCase("Dune")).thenReturn(Optional.of(new Saga(1, "Dune")));
        assertThrows(ConflictException.class, () -> sagaService.crear(new Saga(0, "Dune")));
        verify(sagaRepository, never()).save(any());
    }

    @Test
    void eliminar_sagaWithAssociatedBooks_throwsBadRequest() {
        when(sagaRepository.findById(2)).thenReturn(Optional.of(new Saga(2, "Harry Potter")));
        when(libroRepository.existsBySaga_IdSaga(2)).thenReturn(true);

        assertThrows(BadRequestException.class, () -> sagaService.eliminar(2));
        verify(sagaRepository, never()).deleteById(any());
    }

    @Test
    void eliminar_sagaWithoutBooks_deletesSuccessfully() {
        when(sagaRepository.findById(3)).thenReturn(Optional.of(new Saga(3, "Saga Vacía")));
        when(libroRepository.existsBySaga_IdSaga(3)).thenReturn(false);

        sagaService.eliminar(3);

        verify(sagaRepository).deleteById(3);
    }
}

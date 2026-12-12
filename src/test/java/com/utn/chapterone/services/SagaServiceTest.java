package com.utn.chapterone.services;

import com.utn.chapterone.dto.saga.SagaDTO;
import com.utn.chapterone.dto.saga.SagaInputDTO;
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
        when(sagaRepository.findByNombreIgnoreCase("Fundación")).thenReturn(Optional.empty());
        when(sagaRepository.save(any(Saga.class))).thenAnswer(inv -> {
            Saga s = inv.getArgument(0);
            s.setIdSaga(10);
            return s;
        });

        SagaDTO created = sagaService.crear(new SagaInputDTO("  Fundación  "));

        assertEquals(10, created.getIdSaga());
        assertEquals("Fundación", created.getNombre());
        verify(sagaRepository).save(any(Saga.class));
    }

    @Test
    void crear_blankNombre_throwsBadRequest() {
        assertThrows(BadRequestException.class, () -> sagaService.crear(new SagaInputDTO("   ")));
        verify(sagaRepository, never()).save(any());
    }

    @Test
    void crear_duplicateNombre_throwsConflict() {
        when(sagaRepository.findByNombreIgnoreCase("Dune")).thenReturn(Optional.of(new Saga(1, "Dune")));
        assertThrows(ConflictException.class, () -> sagaService.crear(new SagaInputDTO("Dune")));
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

package com.utn.chapterone.services;

import com.utn.chapterone.dto.autor.AutorDetalleDto;
import com.utn.chapterone.dto.autor.AutorInputDTO;
import com.utn.chapterone.entities.Autor;
import com.utn.chapterone.entities.Libro;
import com.utn.chapterone.exceptions.ConflictException;
import com.utn.chapterone.exceptions.ResourceNotFoundException;
import com.utn.chapterone.repositories.AutorRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AutorServiceTest {

    @Mock
    private AutorRepository autorRepository;

    @Mock
    private ImageStorageService imageStorageService;

    @InjectMocks
    private AutorService autorService;

    @Test
    void actualizarFoto_replacesPhotoAndDeletesPreviousExternalFile() {
        Autor autor = new Autor();
        autor.setIdAutor(5);
        autor.setNombre("Jorge");
        autor.setApellido("Borges");
        autor.setUrlFoto("/uploads/autores/autor-5-old.jpg");

        MockMultipartFile file = new MockMultipartFile("file", "nueva.png", "image/png", new byte[]{1, 2, 3});

        when(autorRepository.findById(5)).thenReturn(Optional.of(autor));
        when(imageStorageService.saveImage(ImageStorageService.ENTITY_AUTORES, 5, file))
                .thenReturn("/uploads/autores/autor-5-new.png");
        when(autorRepository.save(autor)).thenReturn(autor);

        AutorDetalleDto result = autorService.actualizarFoto(5, file);

        assertEquals("/uploads/autores/autor-5-new.png", result.getUrlFoto());
        verify(imageStorageService).scheduleCleanupAfterReplace("/uploads/autores/autor-5-old.jpg", "/uploads/autores/autor-5-new.png");
    }

    @Test
    void actualizarFoto_missingAutor_throwsNotFoundWithoutSavingFile() {
        MockMultipartFile file = new MockMultipartFile("file", "nueva.png", "image/png", new byte[]{1, 2, 3});
        when(autorRepository.findById(99)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> autorService.actualizarFoto(99, file));
        verify(imageStorageService, never()).saveImage(any(), any(), any());
    }

    @Test
    void actualizar_whenUrlFotoNull_preservesExistingPhoto() {
        Autor existing = new Autor();
        existing.setIdAutor(5);
        existing.setNombre("Jorge");
        existing.setApellido("Borges");
        existing.setUrlFoto("/uploads/autores/autor-5-existing.jpg");

        AutorInputDTO payload = new AutorInputDTO();
        payload.setNombre("Jorge Luis");
        payload.setApellido("Borges");
        payload.setLugarNacimiento("Buenos Aires");
        payload.setLugarFallecimiento("Ginebra");
        payload.setUrlFoto(null);

        when(autorRepository.findById(5)).thenReturn(Optional.of(existing));
        when(autorRepository.save(existing)).thenReturn(existing);

        AutorDetalleDto updated = autorService.actualizar(5, payload);

        assertEquals("Jorge Luis", updated.getNombre());
        assertEquals("Buenos Aires", updated.getLugarNacimiento());
        assertEquals("Ginebra", updated.getLugarFallecimiento());
        assertEquals("/uploads/autores/autor-5-existing.jpg", updated.getUrlFoto());
    }

    @Test
    void eliminar_autorConLibros_throwsConflict() {
        Autor existing = new Autor();
        existing.setIdAutor(5);
        Libro libro = new Libro();
        libro.setIdLibro(10);
        existing.setLibros(java.util.List.of(libro));

        when(autorRepository.findById(5)).thenReturn(Optional.of(existing));

        assertThrows(ConflictException.class, () -> autorService.eliminar(5));
        verify(autorRepository, never()).deleteById(any());
    }

    @Test
    void eliminar_deletesEntityAndCleansExternalPhoto() {
        Autor existing = new Autor();
        existing.setIdAutor(5);
        existing.setUrlFoto("/uploads/autores/autor-5-uploaded.jpg");

        when(autorRepository.findById(5)).thenReturn(Optional.of(existing));

        autorService.eliminar(5);

        verify(autorRepository).deleteById(5);
        verify(imageStorageService).scheduleDeleteAfterCommit("/uploads/autores/autor-5-uploaded.jpg");
    }
}

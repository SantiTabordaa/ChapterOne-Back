package com.utn.chapterone.services;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import com.utn.chapterone.dto.autor.AutorInputDTO;
import com.utn.chapterone.dto.autor.AutorListadoDto;
import com.utn.chapterone.dto.autor.AutorDetalleDto;
import com.utn.chapterone.dto.autor.LibroAutorDto;
import com.utn.chapterone.entities.Autor;
import com.utn.chapterone.exceptions.ConflictException;
import com.utn.chapterone.exceptions.ResourceNotFoundException;
import com.utn.chapterone.repositories.AutorRepository;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class AutorService {

    private final AutorRepository autorRepository;
    private final ImageStorageService imageStorageService;

    public AutorService(AutorRepository autorRepository, ImageStorageService imageStorageService) {
        this.autorRepository = autorRepository;
        this.imageStorageService = imageStorageService;
    }

    public List<AutorListadoDto> obtenerTodos() {
        return obtenerListado();
    }

    public List<AutorListadoDto> obtenerListado() {
        return autorRepository.findAll().stream()
            .map(this::mapearAutorListado)
            .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public AutorDetalleDto obtenerPorId(Integer id) {
        Autor autor = autorRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Autor no encontrado"));
        return toDetalleDto(autor);
    }

    public AutorDetalleDto crear(AutorInputDTO input) {
        Autor autor = new Autor();
        aplicarDatos(autor, input);
        if (input.getUrlFoto() != null && !input.getUrlFoto().isBlank()) {
            autor.setUrlFoto(input.getUrlFoto().trim());
        }
        return toDetalleDto(autorRepository.save(autor));
    }

    public AutorDetalleDto actualizar(Integer id, AutorInputDTO input) {
        Autor autor = autorRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Autor no encontrado"));

        aplicarDatos(autor, input);
        if (input.getUrlFoto() != null && !input.getUrlFoto().isBlank()) {
            autor.setUrlFoto(input.getUrlFoto().trim());
        }

        return toDetalleDto(autorRepository.save(autor));
    }

    @Transactional
    public AutorDetalleDto actualizarFoto(Integer id, MultipartFile file) {
        Autor autor = autorRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Autor no encontrado"));

        String previousUrl = autor.getUrlFoto();
        String newUrl = imageStorageService.saveImage(ImageStorageService.ENTITY_AUTORES, id, file);
        autor.setUrlFoto(newUrl);
        Autor actualizado = autorRepository.save(autor);

        imageStorageService.scheduleCleanupAfterReplace(previousUrl, newUrl);
        return toDetalleDto(actualizado);
    }

    @Transactional
    public void eliminar(Integer id) {
        Autor autor = autorRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Autor no encontrado"));
        if (autor.getLibros() != null && !autor.getLibros().isEmpty()) {
            throw new ConflictException("No se puede eliminar un autor que tiene libros asociados.");
        }
        String previousUrl = autor.getUrlFoto();
        autorRepository.deleteById(id);
        imageStorageService.scheduleDeleteAfterCommit(previousUrl);
    }

    private void aplicarDatos(Autor autor, AutorInputDTO input) {
        autor.setNombre(input.getNombre().trim());
        autor.setApellido(input.getApellido().trim());
        autor.setPseudonimo(trimOrNull(input.getPseudonimo()));
        autor.setNacionalidad(trimOrNull(input.getNacionalidad()));
        autor.setFechaNacimiento(input.getFechaNacimiento());
        autor.setFechaFallecimiento(input.getFechaFallecimiento());
        autor.setLugarNacimiento(trimOrNull(input.getLugarNacimiento()));
        autor.setLugarFallecimiento(trimOrNull(input.getLugarFallecimiento()));
        autor.setResumen(trimOrNull(input.getResumen()));
    }

    private String trimOrNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private AutorDetalleDto toDetalleDto(Autor autor) {
        AutorDetalleDto dto = new AutorDetalleDto();
        dto.setIdAutor(autor.getIdAutor());
        dto.setNombre(autor.getNombre());
        dto.setApellido(autor.getApellido());
        dto.setPseudonimo(autor.getPseudonimo());
        dto.setNacionalidad(autor.getNacionalidad());
        dto.setFechaNacimiento(autor.getFechaNacimiento());
        dto.setFechaFallecimiento(autor.getFechaFallecimiento());
        dto.setResumen(autor.getResumen());
        dto.setLugarNacimiento(autor.getLugarNacimiento());
        dto.setLugarFallecimiento(autor.getLugarFallecimiento());
        dto.setUrlFoto(autor.getUrlFoto());
        List<LibroAutorDto> libros = autor.getLibros() == null
                ? List.of()
                : autor.getLibros().stream()
                        .map(libro -> new LibroAutorDto(
                            libro.getIdLibro(),
                            libro.getTitulo(),
                            libro.getNroTomo()
                        ))
                        .toList();
        dto.setLibros(libros);
        return dto;
    }

    private AutorListadoDto mapearAutorListado(Autor autor) {
        return new AutorListadoDto(
            autor.getIdAutor(),
            autor.getNombre(),
            autor.getApellido(),
            autor.getPseudonimo(),
            autor.getNacionalidad(),
            autor.getUrlFoto()
        );
    }
}

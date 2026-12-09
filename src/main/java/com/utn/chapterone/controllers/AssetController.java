package com.utn.chapterone.controllers;

import com.utn.chapterone.services.ImageStorageService;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.net.MalformedURLException;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Optional;

@RestController
public class AssetController {

    private final ImageStorageService imageStorageService;

    public AssetController(ImageStorageService imageStorageService) {
        this.imageStorageService = imageStorageService;
    }

    @GetMapping("/uploads/{entidad}/{nombre}")
    public ResponseEntity<Resource> getAsset(
            @PathVariable String entidad,
            @PathVariable String nombre
    ) throws MalformedURLException {
        if (!imageStorageService.isSupportedEntity(entidad) || !imageStorageService.isValidFileName(nombre)) {
            return ResponseEntity.badRequest().build();
        }

        Optional<Path> resolved = imageStorageService.resolveAsset(entidad, nombre);
        if (resolved.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        Resource resource = new UrlResource(resolved.get().toUri());
        MediaType contentType = resolveMediaType(resource, nombre);

        return ResponseEntity.ok().contentType(contentType).body(resource);
    }

    private MediaType resolveMediaType(Resource resource, String nombre) {
        if (nombre.toLowerCase(Locale.ROOT).endsWith(".webp")) {
            return MediaType.parseMediaType("image/webp");
        }
        return MediaTypeFactory.getMediaType(resource)
                .orElse(MediaType.APPLICATION_OCTET_STREAM);
    }
}

package com.utn.chapterone.controllers;

import com.utn.chapterone.services.ImageStorageService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AssetControllerTest {

    @Mock
    private ImageStorageService imageStorageService;

    @InjectMocks
    private AssetController assetController;

    @TempDir
    Path tempDir;

    @Test
    void getAsset_disallowedEntity_returns400() throws Exception {
        when(imageStorageService.isSupportedEntity("profileImage")).thenReturn(false);

        ResponseEntity<Resource> response = assetController.getAsset("profileImage", "avatar.jpg");

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    }

    @Test
    void getAsset_missingFile_returns404() throws Exception {
        when(imageStorageService.isSupportedEntity("libros")).thenReturn(true);
        when(imageStorageService.isValidFileName("inexistente.jpg")).thenReturn(true);
        when(imageStorageService.resolveAsset("libros", "inexistente.jpg")).thenReturn(Optional.empty());

        ResponseEntity<Resource> response = assetController.getAsset("libros", "inexistente.jpg");

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    }

    @Test
    void getAsset_existingWebp_returns200WithWebpMediaType() throws Exception {
        Path webpFile = tempDir.resolve("cover.webp");
        Files.write(webpFile, new byte[]{'R', 'I', 'F', 'F', 0, 0, 0, 0, 'W', 'E', 'B', 'P'});

        when(imageStorageService.isSupportedEntity("libros")).thenReturn(true);
        when(imageStorageService.isValidFileName("cover.webp")).thenReturn(true);
        when(imageStorageService.resolveAsset("libros", "cover.webp")).thenReturn(Optional.of(webpFile));

        ResponseEntity<Resource> response = assetController.getAsset("libros", "cover.webp");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(MediaType.parseMediaType("image/webp"), response.getHeaders().getContentType());
        assertNotNull(response.getBody());
    }
}

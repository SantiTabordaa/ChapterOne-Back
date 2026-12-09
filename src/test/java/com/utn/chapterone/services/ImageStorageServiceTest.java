package com.utn.chapterone.services;

import com.utn.chapterone.exceptions.BadRequestException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class ImageStorageServiceTest {

    private static final byte[] VALID_JPEG = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0x00, 0x10};
    private static final byte[] VALID_PNG = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x00};
    private static final byte[] VALID_WEBP = new byte[]{'R', 'I', 'F', 'F', 0x24, 0x00, 0x00, 0x00, 'W', 'E', 'B', 'P'};

    @TempDir
    Path externalDir;

    @TempDir
    Path seedDir;

    private ImageStorageService service;

    @BeforeEach
    void setUp() {
        service = new ImageStorageService(externalDir, seedDir);
    }

    @Test
    void saveImage_validJpegPngWebp_savesToExternalDirAndReturnsRelativeUrl() {
        MockMultipartFile jpg = new MockMultipartFile("file", "portada.JPEG", "image/jpeg", VALID_JPEG);
        MockMultipartFile png = new MockMultipartFile("file", "autor.png", "image/png", VALID_PNG);
        MockMultipartFile webp = new MockMultipartFile("file", "cover.webp", "image/webp", VALID_WEBP);

        String jpgUrl = service.saveImage(ImageStorageService.ENTITY_LIBROS, 12, jpg);
        String pngUrl = service.saveImage(ImageStorageService.ENTITY_AUTORES, 7, png);
        String webpUrl = service.saveImage(ImageStorageService.ENTITY_LIBROS, 15, webp);

        assertTrue(jpgUrl.matches("^/uploads/libros/libro-12-[0-9a-f-]+\\.jpg$"));
        assertTrue(pngUrl.matches("^/uploads/autores/autor-7-[0-9a-f-]+\\.png$"));
        assertTrue(webpUrl.matches("^/uploads/libros/libro-15-[0-9a-f-]+\\.webp$"));

        String jpgName = jpgUrl.substring("/uploads/libros/".length());
        assertTrue(Files.exists(externalDir.resolve("libros").resolve(jpgName)));
        assertFalse(Files.exists(seedDir.resolve("libros").resolve(jpgName)));
    }

    @Test
    void saveImage_emptyFile_throwsBadRequest() {
        MockMultipartFile empty = new MockMultipartFile("file", "a.jpg", "image/jpeg", new byte[0]);
        assertThrows(BadRequestException.class, () -> service.saveImage(ImageStorageService.ENTITY_LIBROS, 1, empty));
    }

    @Test
    void saveImage_disallowedExtensionOrSpoofedBytes_throwsBadRequest() {
        MockMultipartFile svg = new MockMultipartFile("file", "x.svg", "image/svg+xml", "<svg/>".getBytes(StandardCharsets.UTF_8));
        MockMultipartFile fakeJpg = new MockMultipartFile("file", "fake.jpg", "image/jpeg", "not an image".getBytes(StandardCharsets.UTF_8));
        MockMultipartFile mismatchedExt = new MockMultipartFile("file", "es-png.jpg", "image/jpeg", VALID_PNG);

        assertThrows(BadRequestException.class, () -> service.saveImage(ImageStorageService.ENTITY_LIBROS, 1, svg));
        assertThrows(BadRequestException.class, () -> service.saveImage(ImageStorageService.ENTITY_LIBROS, 1, fakeJpg));
        assertThrows(BadRequestException.class, () -> service.saveImage(ImageStorageService.ENTITY_LIBROS, 1, mismatchedExt));
    }

    @Test
    void saveImage_exceedingMaxSize_throwsBadRequest() {
        byte[] oversized = new byte[5 * 1024 * 1024 + 1];
        oversized[0] = (byte) 0xFF;
        oversized[1] = (byte) 0xD8;
        oversized[2] = (byte) 0xFF;
        MockMultipartFile big = new MockMultipartFile("file", "big.jpg", "image/jpeg", oversized);

        assertThrows(BadRequestException.class, () -> service.saveImage(ImageStorageService.ENTITY_LIBROS, 1, big));
    }

    @Test
    void resolveAsset_prioritizesExternalThenFallsBackToSeedAndBlocksTraversal() throws Exception {
        Path seedFile = seedDir.resolve("libros").resolve("seed-book.jpg");
        Files.createDirectories(seedFile.getParent());
        Files.write(seedFile, VALID_JPEG);

        Path sharedSeed = seedDir.resolve("libros").resolve("shared.jpg");
        Files.write(sharedSeed, VALID_JPEG);

        Path externalOverride = externalDir.resolve("libros").resolve("shared.jpg");
        Files.createDirectories(externalOverride.getParent());
        Files.write(externalOverride, VALID_PNG);

        assertEquals(Optional.of(seedFile), service.resolveAsset("libros", "seed-book.jpg"));
        assertEquals(Optional.of(externalOverride), service.resolveAsset("libros", "shared.jpg"));
        assertTrue(service.resolveAsset("libros", "../secret.jpg").isEmpty());
        assertTrue(service.resolveAsset("profileImage", "a.jpg").isEmpty());
    }

    @Test
    void deleteIfExternal_deletesExternalFileButNeverTouchesSeedFile() throws Exception {
        Path externalFile = externalDir.resolve("autores").resolve("autor-1-abc.jpg");
        Files.createDirectories(externalFile.getParent());
        Files.write(externalFile, VALID_JPEG);

        Path seedFile = seedDir.resolve("autores").resolve("jorge-borges.jpg");
        Files.createDirectories(seedFile.getParent());
        Files.write(seedFile, VALID_JPEG);

        service.deleteIfExternal("/uploads/autores/autor-1-abc.jpg");
        service.deleteIfExternal("/uploads/autores/jorge-borges.jpg");

        assertFalse(Files.exists(externalFile));
        assertTrue(Files.exists(seedFile), "Nunca debe borrar assets del seed en el repo");
    }

    @Test
    void constructor_blankConfiguredDir_fallsBackToUserHomeUploads() {
        ImageStorageService defaultService = new ImageStorageService("   ");
        Path expected = Paths.get(System.getProperty("user.home"), "uploads").toAbsolutePath().normalize();
        assertEquals(expected, defaultService.getExternalUploadsDir());
    }

    @Test
    void saveImage_mismatchedMimeTypeAndExtension_throwsBadRequest() {
        MockMultipartFile mismatchedMime = new MockMultipartFile("file", "real.jpg", "image/png", VALID_JPEG);
        assertThrows(BadRequestException.class, () -> service.saveImage(ImageStorageService.ENTITY_LIBROS, 1, mismatchedMime));
    }
}

package com.utn.chapterone.services;

import com.utn.chapterone.exceptions.BadRequestException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
public class ImageStorageService {

    public static final String ENTITY_LIBROS = "libros";
    public static final String ENTITY_AUTORES = "autores";
    public static final String ENTITY_USUARIOS = "usuarios";

    private static final Logger log = LoggerFactory.getLogger(ImageStorageService.class);
    private static final Map<String, String> ENTITY_PREFIXES = Map.of(
            ENTITY_LIBROS, "libro",
            ENTITY_AUTORES, "autor",
            ENTITY_USUARIOS, "usuario"
    );
    private static final Map<String, Set<String>> MIME_TYPES_BY_EXTENSION = Map.of(
            "jpg", Set.of("image/jpeg", "image/jpg"),
            "png", Set.of("image/png"),
            "webp", Set.of("image/webp")
    );
    private static final long MAX_FILE_SIZE_BYTES = 5L * 1024 * 1024;

    private final Path externalUploadsDir;
    private final Path seedUploadsDir;

    @Autowired
    public ImageStorageService(
            @Value("${app.uploads.dir:}") String externalUploadsDir
    ) {
        this(resolveExternalRoot(externalUploadsDir), Paths.get("uploads"));
    }

    ImageStorageService(Path externalUploadsDir, Path seedUploadsDir) {
        this.externalUploadsDir = externalUploadsDir.toAbsolutePath().normalize();
        this.seedUploadsDir = seedUploadsDir.toAbsolutePath().normalize();
    }

    private static Path resolveExternalRoot(String configuredDir) {
        if (configuredDir == null || configuredDir.isBlank()) {
            return Paths.get(System.getProperty("user.home"), "uploads");
        }
        return Paths.get(configuredDir.trim());
    }

    Path getExternalUploadsDir() {
        return externalUploadsDir;
    }

    public String saveImage(String entity, Integer entityId, MultipartFile file) {
        if (!isSupportedEntity(entity)) {
            throw new BadRequestException("Entidad de carga de imagen no soportada: " + entity);
        }
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Debe seleccionar una imagen válida.");
        }
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new BadRequestException("La imagen supera el tamaño máximo permitido de 5 MB.");
        }

        String extension = extractValidatedExtension(file.getOriginalFilename());
        validateContentTypeMatchesExtension(file.getContentType(), extension);

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException ex) {
            throw new BadRequestException("No se pudo leer el archivo de imagen.");
        }

        String detectedFormat = detectImageFormat(bytes);
        if (detectedFormat == null || !detectedFormat.equals(extension)) {
            throw new BadRequestException("El archivo no es una imagen válida (formatos permitidos: JPG, PNG, WEBP).");
        }

        String prefix = ENTITY_PREFIXES.get(entity);
        String fileName = prefix + "-" + entityId + "-" + UUID.randomUUID() + "." + extension;
        Path targetPath = resolveSafePath(externalUploadsDir, entity, fileName)
                .orElseThrow(() -> new BadRequestException("Nombre de archivo inválido."));

        try {
            Files.createDirectories(targetPath.getParent());
            Files.write(targetPath, bytes);
        } catch (IOException ex) {
            throw new IllegalStateException("No se pudo guardar la imagen en disco.", ex);
        }

        return "/uploads/" + entity + "/" + fileName;
    }

    public Optional<Path> resolveAsset(String entity, String fileName) {
        if (!isSupportedEntity(entity) || !isValidFileName(fileName)) {
            return Optional.empty();
        }

        Optional<Path> external = resolveExistingFile(externalUploadsDir, entity, fileName);
        if (external.isPresent()) {
            return external;
        }
        return resolveExistingFile(seedUploadsDir, entity, fileName);
    }

    public void deleteIfExternal(String relativeUrl) {
        resolveExternalUrlPath(relativeUrl).ifPresent(target -> {
            try {
                Files.deleteIfExists(target);
            } catch (IOException ex) {
                log.warn("No se pudo eliminar la imagen anterior {}: {}", target, ex.getMessage());
            }
        });
    }

    /**
     * Registra la limpieza del archivo anterior tras el commit (y del nuevo si hay rollback).
     * Si no hay transacción activa, elimina el archivo anterior de inmediato.
     */
    public void scheduleCleanupAfterReplace(String previousUrl, String newUrl) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    if (previousUrl != null && !previousUrl.equals(newUrl)) {
                        deleteIfExternal(previousUrl);
                    }
                }

                @Override
                public void afterCompletion(int status) {
                    if (status != STATUS_COMMITTED) {
                        deleteIfExternal(newUrl);
                    }
                }
            });
        } else if (previousUrl != null && !previousUrl.equals(newUrl)) {
            deleteIfExternal(previousUrl);
        }
    }

    public void scheduleDeleteAfterCommit(String relativeUrl) {
        if (relativeUrl == null) {
            return;
        }
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    deleteIfExternal(relativeUrl);
                }
            });
        } else {
            deleteIfExternal(relativeUrl);
        }
    }

    public boolean isSupportedEntity(String entity) {
        return entity != null && ENTITY_PREFIXES.containsKey(entity);
    }

    public boolean isValidFileName(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            return false;
        }
        return !fileName.contains("/")
                && !fileName.contains("\\")
                && !fileName.contains("..");
    }

    private Optional<Path> resolveSafePath(Path baseDir, String entity, String fileName) {
        if (!isSupportedEntity(entity) || !isValidFileName(fileName)) {
            return Optional.empty();
        }
        Path entityDir = baseDir.resolve(entity).normalize();
        Path target = entityDir.resolve(fileName).normalize();
        if (!target.startsWith(entityDir)) {
            return Optional.empty();
        }
        return Optional.of(target);
    }

    private Optional<Path> resolveExistingFile(Path baseDir, String entity, String fileName) {
        return resolveSafePath(baseDir, entity, fileName)
                .filter(candidate -> Files.exists(candidate) && Files.isRegularFile(candidate));
    }

    private Optional<Path> resolveExternalUrlPath(String relativeUrl) {
        if (relativeUrl == null || !relativeUrl.startsWith("/uploads/")) {
            return Optional.empty();
        }
        String remainder = relativeUrl.substring("/uploads/".length());
        String[] parts = remainder.split("/");
        if (parts.length != 2) {
            return Optional.empty();
        }
        return resolveSafePath(externalUploadsDir, parts[0], parts[1]);
    }

    private String extractValidatedExtension(String originalFilename) {
        if (originalFilename == null || originalFilename.isBlank()) {
            throw new BadRequestException("El archivo debe tener un nombre con extensión válida (JPG, PNG o WEBP).");
        }
        String cleaned = StringUtils.cleanPath(originalFilename);
        int dotIndex = cleaned.lastIndexOf('.');
        if (dotIndex < 0 || dotIndex == cleaned.length() - 1) {
            throw new BadRequestException("El archivo debe tener una extensión válida (JPG, PNG o WEBP).");
        }
        String ext = cleaned.substring(dotIndex + 1).toLowerCase(Locale.ROOT);
        String normalized = ext.equals("jpeg") ? "jpg" : ext;
        if (!MIME_TYPES_BY_EXTENSION.containsKey(normalized)) {
            throw new BadRequestException("Formato de imagen no soportado. Permitidos: JPG, PNG, WEBP.");
        }
        return normalized;
    }

    private void validateContentTypeMatchesExtension(String contentType, String normalizedExtension) {
        if (contentType == null || contentType.isBlank()) {
            return;
        }
        String normalized = contentType.toLowerCase(Locale.ROOT).split(";")[0].trim();
        Set<String> expectedMimes = MIME_TYPES_BY_EXTENSION.get(normalizedExtension);
        if (expectedMimes == null || !expectedMimes.contains(normalized)) {
            throw new BadRequestException("El tipo MIME no coincide con la extensión del archivo (permitidos: JPG, PNG, WEBP).");
        }
    }

    private String detectImageFormat(byte[] bytes) {
        if (bytes == null || bytes.length < 4) {
            return null;
        }
        // JPEG: FF D8 FF
        if ((bytes[0] & 0xFF) == 0xFF
                && (bytes[1] & 0xFF) == 0xD8
                && (bytes[2] & 0xFF) == 0xFF) {
            return "jpg";
        }
        // PNG: 89 50 4E 47 0D 0A 1A 0A
        if (bytes.length >= 8
                && (bytes[0] & 0xFF) == 0x89
                && bytes[1] == 0x50
                && bytes[2] == 0x4E
                && bytes[3] == 0x47
                && bytes[4] == 0x0D
                && bytes[5] == 0x0A
                && bytes[6] == 0x1A
                && bytes[7] == 0x0A) {
            return "png";
        }
        // WEBP: "RIFF" + 4 bytes + "WEBP"
        if (bytes.length >= 12
                && bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F'
                && bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P') {
            return "webp";
        }
        return null;
    }
}

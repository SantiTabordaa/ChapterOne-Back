package com.utn.chapterone.services;

import com.utn.chapterone.exceptions.BadRequestException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
public class ImageStorageService {

    public static final String ENTITY_LIBROS = "libros";
    public static final String ENTITY_AUTORES = "autores";

    private static final Logger log = LoggerFactory.getLogger(ImageStorageService.class);
    private static final Set<String> ALLOWED_ENTITIES = Set.of(ENTITY_LIBROS, ENTITY_AUTORES);
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "image/jpeg",
            "image/jpg",
            "image/png",
            "image/webp"
    );
    private static final long MAX_FILE_SIZE_BYTES = 5L * 1024 * 1024;

    private final Path externalUploadsDir;
    private final Path seedUploadsDir;

    @Autowired
    public ImageStorageService(
            @Value("${app.uploads.dir:${user.home}/uploads}") String externalUploadsDir
    ) {
        this(Paths.get(externalUploadsDir), Paths.get("uploads"));
    }

    ImageStorageService(Path externalUploadsDir, Path seedUploadsDir) {
        this.externalUploadsDir = externalUploadsDir.toAbsolutePath().normalize();
        this.seedUploadsDir = seedUploadsDir.toAbsolutePath().normalize();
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
        validateContentType(file.getContentType());

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException ex) {
            throw new BadRequestException("No se pudo leer el archivo de imagen.");
        }

        String detectedFormat = detectImageFormat(bytes);
        if (detectedFormat == null || !matchesExtension(detectedFormat, extension)) {
            throw new BadRequestException("El archivo no es una imagen válida (formatos permitidos: JPG, PNG, WEBP).");
        }

        String prefix = ENTITY_LIBROS.equals(entity) ? "libro" : "autor";
        String fileName = prefix + "-" + entityId + "-" + UUID.randomUUID() + "." + extension;

        Path entityDir = externalUploadsDir.resolve(entity).normalize();
        Path targetPath = entityDir.resolve(fileName).normalize();
        if (!targetPath.startsWith(entityDir)) {
            throw new BadRequestException("Nombre de archivo inválido.");
        }

        try {
            Files.createDirectories(entityDir);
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

        Optional<Path> external = resolveInBase(externalUploadsDir, entity, fileName);
        if (external.isPresent()) {
            return external;
        }
        return resolveInBase(seedUploadsDir, entity, fileName);
    }

    public void deleteIfExternal(String relativeUrl) {
        if (relativeUrl == null || !relativeUrl.startsWith("/uploads/")) {
            return;
        }
        String remainder = relativeUrl.substring("/uploads/".length());
        String[] parts = remainder.split("/");
        if (parts.length != 2) {
            return;
        }

        String entity = parts[0];
        String fileName = parts[1];
        if (!isSupportedEntity(entity) || !isValidFileName(fileName)) {
            return;
        }

        Path entityDir = externalUploadsDir.resolve(entity).normalize();
        Path target = entityDir.resolve(fileName).normalize();
        if (!target.startsWith(entityDir)) {
            return;
        }

        try {
            Files.deleteIfExists(target);
        } catch (IOException ex) {
            log.warn("No se pudo eliminar la imagen anterior {}: {}", target, ex.getMessage());
        }
    }

    public boolean isSupportedEntity(String entity) {
        return entity != null && ALLOWED_ENTITIES.contains(entity);
    }

    public boolean isValidFileName(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            return false;
        }
        return !fileName.contains("/")
                && !fileName.contains("\\")
                && !fileName.contains("..");
    }

    private Optional<Path> resolveInBase(Path baseDir, String entity, String fileName) {
        Path entityDir = baseDir.resolve(entity).normalize();
        Path candidate = entityDir.resolve(fileName).normalize();
        if (!candidate.startsWith(entityDir)) {
            return Optional.empty();
        }
        if (Files.exists(candidate) && Files.isRegularFile(candidate)) {
            return Optional.of(candidate);
        }
        return Optional.empty();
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
        if (!Set.of("jpg", "jpeg", "png", "webp").contains(ext)) {
            throw new BadRequestException("Formato de imagen no soportado. Permitidos: JPG, PNG, WEBP.");
        }
        return ext.equals("jpeg") ? "jpg" : ext;
    }

    private void validateContentType(String contentType) {
        if (contentType == null || contentType.isBlank()) {
            return;
        }
        String normalized = contentType.toLowerCase(Locale.ROOT).split(";")[0].trim();
        if (!ALLOWED_CONTENT_TYPES.contains(normalized)) {
            throw new BadRequestException("Tipo de contenido no permitido. Debe ser una imagen JPG, PNG o WEBP.");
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

    private boolean matchesExtension(String detectedFormat, String normalizedExtension) {
        return detectedFormat.equals(normalizedExtension);
    }
}

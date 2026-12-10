package com.utn.chapterone.controllers;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.utn.chapterone.dto.auth.AuthResponse;
import com.utn.chapterone.dto.auth.ForgotPasswordRequest;
import com.utn.chapterone.dto.auth.LoginRequest;
import com.utn.chapterone.dto.auth.RegisterRequest;
import com.utn.chapterone.dto.auth.ResetPasswordRequest;
import com.utn.chapterone.entities.Usuario;
import com.utn.chapterone.exceptions.BadRequestException;
import com.utn.chapterone.exceptions.UnauthorizedException;
import com.utn.chapterone.security.JwtService;
import com.utn.chapterone.services.PasswordResetService;
import com.utn.chapterone.services.UsuarioService;
import jakarta.validation.Valid;



@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UsuarioService usuarioService;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;
    private final PasswordResetService passwordResetService;
    private final String UPLOAD_DIR = Paths.get(System.getProperty("user.home"), "uploads", "profileImage").toString();
    private final String GET_AVATAR_URL = "http://localhost:8080/images/profile/";

    public AuthController(
            UsuarioService usuarioService,
            JwtService jwtService,
            PasswordEncoder passwordEncoder,
            PasswordResetService passwordResetService
    ) {
        this.usuarioService = usuarioService;
        this.jwtService = jwtService;
        this.passwordEncoder = passwordEncoder;
        this.passwordResetService = passwordResetService;
    }

    @PostMapping(value = "/register", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> register(
        @RequestParam(value = "profileImage", required = false) MultipartFile file,
        @RequestParam("nombre") String nombre,
        @RequestParam("apellido") String apellido,
        @RequestParam("email") String email,
        @RequestParam("username") String username,
        @RequestParam("password") String password
    ) {
        if (!password.matches("^(?=.*[a-z])(?=.*[A-Z]).{8,}$")) {
            throw new BadRequestException("La contraseña no cumple con los requisitos mínimos de seguridad.");
        }
        try {
            Path rutaCompleta = null;
            String rutaDB = null;
            Map<String, Object> response = new HashMap<>();

            if (file != null && !file.isEmpty()) {
                // GUARDADO DEL ARCHIVO:
                // limpiar archivo viejo (evitar ataques pathTraversal)
                String originalFilename = StringUtils.cleanPath(Objects.requireNonNull(file.getOriginalFilename()));
                // renombramiento del archivo para evitar duplicados
                String extension = originalFilename.substring(originalFilename.lastIndexOf("."));
                String fileName = username + "_profile" + extension;

                Path rutaDirectorio = Paths.get(UPLOAD_DIR);
                rutaCompleta = rutaDirectorio.resolve(fileName);
                rutaDB = GET_AVATAR_URL + fileName;

                if (!Files.exists(rutaDirectorio)) {
                    Files.createDirectories(rutaDirectorio);
                }

                // guardado en disco
                Files.copy(file.getInputStream(), rutaCompleta, StandardCopyOption.REPLACE_EXISTING);
                response.put("status", "success");
                response.put("usuario", username);
                response.put("archivoRecibido", originalFilename);
                response.put("nombreFinalArchivo", fileName);
            } else {
                response.put("archivoRecibido", "null");
                rutaDB = "noPhotoSelected";
            }
            // Creacion de la RegisterRequest
            RegisterRequest registerRequest = new RegisterRequest(nombre, apellido, email, username, password, rutaDB);
            // guardado en persistencia
            Usuario nuevoUsuario = usuarioService.register(registerRequest);
            String token = jwtService.generateToken(nuevoUsuario);

            response.put("status", "success");
            response.put("token", token);
            response.put("tokenType", "Bearer");
            response.put("expiresInMs", jwtService.getExpirationMs());

            return ResponseEntity.ok(response);
        } catch (IOException e) {
            throw new BadRequestException("Error al guardar imagen: " + e.getMessage());
        }
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        Usuario usuario = usuarioService.obtenerPorUsername(request.getUsername())
                .orElseThrow(() -> new UnauthorizedException("Credenciales inválidas."));

        if (!passwordEncoder.matches(request.getPassword(), usuario.getPassword())) {
            throw new UnauthorizedException("Credenciales inválidas.");
        }

        String token = jwtService.generateToken(usuario);

        AuthResponse response = new AuthResponse(token, jwtService.getExpirationMs());
        return ResponseEntity.ok(response);
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<Map<String, String>> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        passwordResetService.requestPasswordReset(request.getEmail());
        return ResponseEntity.ok(Map.of(
                "message",
                "Si el correo electrónico está registrado, recibirás un enlace para restablecer tu contraseña."
        ));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<Map<String, String>> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        passwordResetService.resetPassword(request.getToken(), request.getNewPassword());
        return ResponseEntity.ok(Map.of(
                "message",
                "Tu contraseña ha sido restablecida correctamente."
        ));
    }
}

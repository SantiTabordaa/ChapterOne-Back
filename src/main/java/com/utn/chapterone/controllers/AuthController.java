package com.utn.chapterone.controllers;

import java.util.HashMap;
import java.util.Map;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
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
        if (password == null || !password.matches("^(?=.*[a-z])(?=.*[A-Z]).{8,}$")) {
            throw new BadRequestException("La contraseña no cumple con los requisitos mínimos de seguridad.");
        }

        String rutaInicial = (file != null && !file.isEmpty()) ? null : "noPhotoSelected";
        RegisterRequest registerRequest = new RegisterRequest(nombre, apellido, email, username, password, rutaInicial);
        Usuario nuevoUsuario = usuarioService.register(registerRequest, file);
        String token = jwtService.generateToken(nuevoUsuario);

        Map<String, Object> response = new HashMap<>();
        response.put("status", "success");
        response.put("usuario", nuevoUsuario.getUsername());
        response.put("token", token);
        response.put("tokenType", "Bearer");
        response.put("expiresInMs", jwtService.getExpirationMs());
        if (nuevoUsuario.getUrlFotoPerfil() != null) {
            response.put("urlFotoPerfil", nuevoUsuario.getUrlFotoPerfil());
        }

        return ResponseEntity.ok(response);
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

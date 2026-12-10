package com.utn.chapterone.services;

import com.utn.chapterone.dto.auth.RegisterRequest;
import com.utn.chapterone.dto.usuario.UsuarioClubDTO;
import com.utn.chapterone.dto.usuario.UsuarioUpdateDTO;
import com.utn.chapterone.entities.Lectura;
import com.utn.chapterone.entities.Usuario;
import com.utn.chapterone.exceptions.BadRequestException;
import com.utn.chapterone.exceptions.ConflictException;
import com.utn.chapterone.exceptions.ResourceNotFoundException;
import com.utn.chapterone.repositories.ClubRepository;
import com.utn.chapterone.repositories.LecturaRepository;
import com.utn.chapterone.repositories.UsuarioRepository;
import com.utn.chapterone.security.Roles;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

@Service
public class UsuarioService {

    private static final String PASSWORD_REGEX = "^(?=.*[a-z])(?=.*[A-Z]).{8,}$";

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final ClubRepository clubRepository;
    private final LecturaRepository lecturaRepository;
    private final ImageStorageService imageStorageService;

    public UsuarioService(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder,
            ClubRepository clubRepository,
            LecturaRepository lecturaRepository,
            ImageStorageService imageStorageService
    ) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.clubRepository = clubRepository;
        this.lecturaRepository = lecturaRepository;
        this.imageStorageService = imageStorageService;
    }

    public List<Usuario> obtenerTodos() {
        return usuarioRepository.findAll();
    }

    public Usuario obtenerPorId(Integer id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado"));
    }

    @Transactional(readOnly = true)
    public List<UsuarioClubDTO> obtenerClubesDeUsuario(Integer id) {
        obtenerPorId(id);
        return clubRepository.findClubesDeUsuario(id).stream()
                .map(club -> new UsuarioClubDTO(club, id))
                .toList();
    }

    public Boolean existeUsuario(String username) {
        return usuarioRepository.existsByUsername(username);
    }

    public Boolean existeEmail(String email) {
        return usuarioRepository.existsByEmail(email);
    }

    public Optional<Usuario> obtenerPorUsername(String username) {
        return usuarioRepository.findByUsername(username);
    }

    @Transactional
    public Usuario register(RegisterRequest registerRequest) {
        return register(registerRequest, null);
    }

    @Transactional
    public Usuario register(RegisterRequest registerRequest, MultipartFile profileImage) {
        if (!validarCampos(registerRequest)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Faltan campos requeridos.");
        }

        String nombre = registerRequest.getNombre().trim();
        String apellido = registerRequest.getApellido().trim();
        String email = registerRequest.getEmail().trim();
        String username = registerRequest.getUsername().trim();

        if (!registerRequest.getPassword().matches(PASSWORD_REGEX)) {
            throw new BadRequestException("La contraseña no cumple con los requisitos mínimos de seguridad.");
        }

        if (existeUsuario(username)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El usuario ya existe.");
        }
        if (existeEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El correo ya está registrado.");
        }

        Usuario usuario = new Usuario();
        usuario.setNombre(nombre);
        usuario.setApellido(apellido);
        usuario.setEmail(email);
        usuario.setUsername(username);
        usuario.setRol(Roles.USER); // Por defecto rol de usuario estándar
        usuario.setUrlFotoPerfil(
                (profileImage == null || profileImage.isEmpty())
                        ? registerRequest.getUrlFotoPerfil()
                        : null
        );
        usuario.setPassword(passwordEncoder.encode(registerRequest.getPassword()));

        Usuario guardado = usuarioRepository.save(usuario);

        if (profileImage != null && !profileImage.isEmpty()) {
            String newUrl = imageStorageService.saveImage(
                    ImageStorageService.ENTITY_USUARIOS,
                    guardado.getIdUsuario(),
                    profileImage
            );
            guardado.setUrlFotoPerfil(newUrl);
            guardado = usuarioRepository.save(guardado);
            imageStorageService.scheduleCleanupAfterReplace(null, newUrl);
        }

        return guardado;
    }

    private Boolean validarCampos(RegisterRequest peticion) {
        return peticion != null &&
                peticion.getApellido() != null && !peticion.getApellido().isBlank() &&
                peticion.getNombre() != null && !peticion.getNombre().isBlank() &&
                peticion.getEmail() != null && !peticion.getEmail().isBlank() &&
                peticion.getUsername() != null && !peticion.getUsername().isBlank() &&
                peticion.getPassword() != null && !peticion.getPassword().isBlank();
    }

    @Transactional
    public Usuario actualizar(Integer id, UsuarioUpdateDTO dto, boolean callerIsAdmin) {
        Usuario usuario = obtenerPorId(id);

        if (dto.getNombre() != null) {
            String nombre = dto.getNombre().trim();
            if (nombre.isBlank()) {
                throw new BadRequestException("El nombre no puede quedar vacío.");
            }
            usuario.setNombre(nombre);
        }
        if (dto.getApellido() != null) {
            String apellido = dto.getApellido().trim();
            if (apellido.isBlank()) {
                throw new BadRequestException("El apellido no puede quedar vacío.");
            }
            usuario.setApellido(apellido);
        }
        if (dto.getEmail() != null) {
            String email = dto.getEmail().trim();
            if (email.isBlank()) {
                throw new BadRequestException("El correo electrónico no puede quedar vacío.");
            }
            if (usuarioRepository.existsByEmailIgnoreCaseAndIdUsuarioNot(email, id)) {
                throw new ConflictException("El correo electrónico ya está registrado por otra cuenta.");
            }
            usuario.setEmail(email);
        }
        if (dto.getUrlFotoPerfil() != null) {
            String url = dto.getUrlFotoPerfil().trim();
            usuario.setUrlFotoPerfil(url.isEmpty() ? null : url);
        }
        if (dto.getUsername() != null) {
            String username = dto.getUsername().trim();
            if (username.isBlank()) {
                throw new BadRequestException("El nombre de usuario no puede quedar vacío.");
            }
            if (usuarioRepository.existsByUsernameIgnoreCaseAndIdUsuarioNot(username, id)) {
                throw new ConflictException("El nombre de usuario ya está en uso.");
            }
            usuario.setUsername(username);
        }

        // Solo un administrador puede modificar el rol de un usuario
        if (dto.getRol() != null && !dto.getRol().isBlank()) {
            if (callerIsAdmin) {
                if (!Roles.esRolValido(dto.getRol())) {
                    throw new BadRequestException("Rol inválido. Valores permitidos: user, admin.");
                }
                String nuevoRol = dto.getRol().trim().toLowerCase();
                if (usuario.isAdmin() && !Roles.ADMIN.equals(nuevoRol)
                        && usuarioRepository.countByRolIgnoreCase(Roles.ADMIN) <= 1) {
                    throw new ConflictException(
                            "No se puede quitar el rol de administrador al último administrador del sistema."
                    );
                }
                usuario.setRol(nuevoRol);
            }
        }

        // Validación y encriptado si se provee nueva contraseña
        String newPassword = dto.getPassword();
        if (newPassword != null && !newPassword.isBlank()) {
            if (!newPassword.matches(PASSWORD_REGEX)) {
                throw new BadRequestException(
                        "La contraseña debe tener al menos 8 caracteres, una mayúscula y una minúscula."
                );
            }
            usuario.setPassword(passwordEncoder.encode(newPassword));
        }

        return usuarioRepository.save(usuario);
    }

    @Transactional
    public Usuario actualizarFotoPerfil(Integer id, MultipartFile file) {
        Usuario usuario = obtenerPorId(id);
        String previousUrl = usuario.getUrlFotoPerfil();
        String newUrl = imageStorageService.saveImage(ImageStorageService.ENTITY_USUARIOS, id, file);
        usuario.setUrlFotoPerfil(newUrl);
        Usuario saved = usuarioRepository.save(usuario);
        imageStorageService.scheduleCleanupAfterReplace(previousUrl, newUrl);
        return saved;
    }

    @Transactional
    public void eliminar(Integer id) {
        Usuario usuario = obtenerPorId(id);

        if (usuario.isAdmin() && usuarioRepository.countByRolIgnoreCase(Roles.ADMIN) <= 1) {
            throw new ConflictException("No se puede eliminar el último administrador del sistema.");
        }

        if (clubRepository.existsByAdmin_IdUsuario(id)) {
            throw new ConflictException(
                    "No se puede eliminar la cuenta porque administra uno o más clubes."
            );
        }

        List<Lectura> lecturas = lecturaRepository.findByUsuario_IdUsuarioOrderByIdLecturaDesc(id);
        if (lecturas != null && !lecturas.isEmpty()) {
            lecturaRepository.deleteAll(lecturas);
            lecturaRepository.flush();
        }

        usuarioRepository.deletePosteosByUsuarioId(id);
        usuarioRepository.deleteSolicitudesByUsuarioId(id);
        usuarioRepository.deletePasswordResetTokensByUsuarioId(id);

        String previousUrl = usuario.getUrlFotoPerfil();
        usuarioRepository.deleteById(id);
        usuarioRepository.flush();
        imageStorageService.scheduleDeleteAfterCommit(previousUrl);
    }

    public String hashPassword(String plainText) {
        return passwordEncoder.encode(plainText);
    }
}

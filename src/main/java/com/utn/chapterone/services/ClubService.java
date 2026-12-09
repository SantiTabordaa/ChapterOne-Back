package com.utn.chapterone.services;

import com.utn.chapterone.dto.autor.AutorDTO;
import com.utn.chapterone.dto.club.ClubDetalleDTO;
import com.utn.chapterone.dto.club.ClubListadoDTO;
import com.utn.chapterone.dto.club.LibroClubMesDTO;
import com.utn.chapterone.dto.club.MiembroClubDTO;
import com.utn.chapterone.dto.resena.ResenaOutputDTO;
import com.utn.chapterone.dto.usuario.UsuarioResumenDTO;
import com.utn.chapterone.entities.Club;
import com.utn.chapterone.entities.Genero;
import com.utn.chapterone.entities.HistorialClub;
import com.utn.chapterone.entities.Libro;
import com.utn.chapterone.entities.Resena;
import com.utn.chapterone.entities.Solicitud;
import com.utn.chapterone.entities.Usuario;
import com.utn.chapterone.exceptions.ResourceNotFoundException;
import com.utn.chapterone.repositories.ClubRepository;
import com.utn.chapterone.repositories.HistorialClubRepository;
import com.utn.chapterone.repositories.LecturaRepository;
import com.utn.chapterone.repositories.PosteoClubRepository;
import com.utn.chapterone.repositories.ResenaRepository;
import com.utn.chapterone.repositories.SolicitudRepository;
import com.utn.chapterone.repositories.UsuarioRepository;
import com.utn.chapterone.security.AuthorizationService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ClubService {

    public static final String ROL_ADMINISTRADOR_CLUB = "administrador_club";

    private final ClubRepository clubRepository;
    private final SolicitudRepository solicitudRepository;
    private final UsuarioRepository usuarioRepository;
    private final HistorialClubRepository historialClubRepository;
    private final PosteoClubRepository posteoClubRepository;
    private final ResenaRepository resenaRepository;
    private final LecturaRepository lecturaRepository;
    private final PosteoClubService posteoClubService;
    private final ResenaService resenaService;
    private final AuthorizationService authz;

    public ClubService(
            ClubRepository clubRepository,
            SolicitudRepository solicitudRepository,
            UsuarioRepository usuarioRepository,
            HistorialClubRepository historialClubRepository,
            PosteoClubRepository posteoClubRepository,
            ResenaRepository resenaRepository,
            LecturaRepository lecturaRepository,
            PosteoClubService posteoClubService,
            ResenaService resenaService,
            AuthorizationService authz
    ) {
        this.clubRepository = clubRepository;
        this.solicitudRepository = solicitudRepository;
        this.usuarioRepository = usuarioRepository;
        this.historialClubRepository = historialClubRepository;
        this.posteoClubRepository = posteoClubRepository;
        this.resenaRepository = resenaRepository;
        this.lecturaRepository = lecturaRepository;
        this.posteoClubService = posteoClubService;
        this.resenaService = resenaService;
        this.authz = authz;
    }

    public List<Club> obtenerTodos() {
        return clubRepository.findAll();
    }

    public Club obtenerPorId(Integer id) {
        return clubRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Club no encontrado"));
    }

    @Transactional(readOnly = true)
    public ClubDetalleDTO obtenerDetalle(Integer id) {
        Club club = obtenerPorId(id);

        Integer adminId = club.getAdmin() != null ? club.getAdmin().getIdUsuario() : null;
        boolean esAdminGlobal = authz.isAdmin();
        boolean esMiembro = authz.isClubMember(id);
        boolean esPrivado = Boolean.TRUE.equals(club.isPrivado());
        boolean puedeGestionar = authz.isClubAdmin(id);
        boolean puedeVerContenidoInterno = authz.canViewClubContent(id);
        boolean puedeVerPosteos = esMiembro || esAdminGlobal;

        ClubDetalleDTO dto = new ClubDetalleDTO();
        dto.setIdClub(club.getIdClub());
        dto.setNombreClub(club.getNombreClub());
        dto.setDescripcion(club.getDescrip());
        dto.setGenero(club.getGenero() != null ? club.getGenero().getNombreGen() : null);
        dto.setEsPrivado(esPrivado);
        dto.setAdmin(club.getAdmin() != null ? new UsuarioResumenDTO(club.getAdmin()) : null);
        dto.setCantidadMiembros(contarMiembrosTotales(id, adminId));
        dto.setEsMiembro(esMiembro);
        dto.setPuedeGestionar(puedeGestionar);
        dto.setPuedeVerContenidoInterno(puedeVerContenidoInterno);
        dto.setPuedeVerPosteos(puedeVerPosteos);

        Optional<HistorialClub> historialActual = historialClubRepository
                .findFirstByClubIdClubOrderByIdHistorialDesc(id);

        if (historialActual.isPresent()) {
            HistorialClub h = historialActual.get();
            dto.setMesAnio(h.getMesAnio());
            if (h.getLibro() != null) {
                dto.setLibroMes(convertirALibroClubMesDto(h.getLibro()));
                if (puedeVerContenidoInterno) {
                    List<Resena> resenasMiembros = resenaRepository.findResenasDeMiembrosPorClubYLibro(
                            id,
                            h.getLibro().getIdLibro(),
                            adminId
                    );
                    dto.setCantidadResenasClub((long) resenasMiembros.size());
                    dto.setPromedioClubLibroMes(calcularPromedioPuntajes(resenasMiembros));
                }
            }
        } else if (puedeVerContenidoInterno) {
            dto.setCantidadResenasClub(0L);
        }

        if (puedeVerPosteos) {
            dto.setPosteos(posteoClubRepository.findByClubIdClubOrderByFechaHoraCreacionDescIdPosteoDesc(id).stream()
                    .map(posteoClubService::toDto)
                    .collect(Collectors.toList()));
        } else {
            dto.setPosteos(List.of());
        }

        if (puedeVerContenidoInterno) {
            dto.setMiembros(construirListadoMiembros(club, adminId));
        } else {
            dto.setMiembros(List.of());
        }

        return dto;
    }

    @Transactional(readOnly = true)
    public List<MiembroClubDTO> obtenerMiembros(Integer idClub) {
        Club club = obtenerPorId(idClub);
        if (!authz.canViewClubContent(idClub)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Solo los miembros pueden ver el listado de miembros en un club privado."
            );
        }
        Integer adminId = club.getAdmin() != null ? club.getAdmin().getIdUsuario() : null;
        return construirListadoMiembros(club, adminId);
    }

    @Transactional
    public void eliminarMiembro(Integer idClub, Integer idUsuario) {
        Club club = obtenerPorId(idClub);
        if (club.getAdmin() != null && Objects.equals(club.getAdmin().getIdUsuario(), idUsuario)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "No se puede eliminar al administrador del club."
            );
        }

        List<Solicitud> aceptadas = solicitudRepository
                .findSolicitudesAceptadasPorClubYUsuario(idClub, idUsuario);
        if (aceptadas.isEmpty()) {
            throw new ResourceNotFoundException("El usuario no es miembro de este club.");
        }

        solicitudRepository.deleteAll(aceptadas);
    }

    @Transactional(readOnly = true)
    public List<ResenaOutputDTO> obtenerResenasLibroMes(Integer idClub) {
        Club club = obtenerPorId(idClub);
        Integer adminId = club.getAdmin() != null ? club.getAdmin().getIdUsuario() : null;
        boolean esAdminGlobal = authz.isAdmin();

        if (!authz.canViewClubContent(idClub)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Solo los miembros pueden ver las reseñas del libro del mes en un club privado."
            );
        }

        Optional<HistorialClub> historialActual = historialClubRepository
                .findFirstByClubIdClubOrderByIdHistorialDesc(idClub);

        if (historialActual.isEmpty() || historialActual.get().getLibro() == null) {
            return List.of();
        }

        Integer idLibro = historialActual.get().getLibro().getIdLibro();
        return resenaRepository.findResenasDeMiembrosPorClubYLibro(idClub, idLibro, adminId).stream()
                .map(resena -> resenaService.toOutputDTO(resena, esAdminGlobal))
                .collect(Collectors.toList());
    }

    public Club crear(Club club) {
        Integer uid = authz.currentUserId();
        if (uid != null) {
            usuarioRepository.findById(uid).ifPresent(club::setAdmin);
        }
        return clubRepository.save(club);
    }

    public Club actualizar(Integer id, Club clubActualizado) {
        Club club = obtenerPorId(id);

        club.setNombreClub(clubActualizado.getNombreClub());
        club.setDescrip(clubActualizado.getDescrip());
        club.setGenero(clubActualizado.getGenero());
        club.setPrivado(clubActualizado.isPrivado());

        if (authz.isAdmin() && clubActualizado.getAdmin() != null) {
            club.setAdmin(clubActualizado.getAdmin());
        }

        return clubRepository.save(club);
    }

    public void eliminar(Integer id) {
        Club club = obtenerPorId(id);
        clubRepository.delete(club);
    }

    public List<ClubListadoDTO> obtenerTodosListado() {
        return clubRepository.findAll().stream()
                .map(this::convertirAListadoDTO)
                .collect(Collectors.toList());
    }

    private Long contarMiembrosTotales(Integer idClub, Integer adminId) {
        Long aceptados = solicitudRepository.contarMiembrosAceptadosExcluyendoAdmin(idClub, adminId);
        long base = aceptados != null ? aceptados : 0L;
        return base + (adminId != null ? 1L : 0L);
    }

    private List<MiembroClubDTO> construirListadoMiembros(Club club, Integer adminId) {
        List<MiembroClubDTO> miembros = new ArrayList<>();
        Set<Integer> idsAgregados = new HashSet<>();

        if (club.getAdmin() != null) {
            miembros.add(new MiembroClubDTO(club.getAdmin(), true));
            if (club.getAdmin().getIdUsuario() != null) {
                idsAgregados.add(club.getAdmin().getIdUsuario());
            }
        }

        List<Solicitud> aceptadas = solicitudRepository
                .findMiembrosAceptadosPorClubExcluyendoAdmin(club.getIdClub(), adminId);
        if (aceptadas != null) {
            for (Solicitud s : aceptadas) {
                Usuario u = s.getUsuario();
                if (u != null && u.getIdUsuario() != null && idsAgregados.add(u.getIdUsuario())) {
                    String rol = (s.getRol() != null && !s.getRol().isBlank())
                            ? s.getRol()
                            : SolicitudService.ROL_MIEMBRO;
                    miembros.add(new MiembroClubDTO(u, rol, s.getFechaUnion(), false));
                }
            }
        }

        return miembros;
    }

    private Double calcularPromedioPuntajes(List<Resena> resenas) {
        if (resenas == null || resenas.isEmpty()) {
            return null;
        }
        double suma = 0.0;
        int conteo = 0;
        for (Resena r : resenas) {
            if (r.getPuntaje() != null) {
                suma += r.getPuntaje();
                conteo++;
            }
        }
        if (conteo == 0) {
            return null;
        }
        return Math.round((suma / conteo) * 100.0) / 100.0;
    }

    private LibroClubMesDTO convertirALibroClubMesDto(Libro libro) {
        List<AutorDTO> autores = libro.getAutores() == null
                ? List.of()
                : libro.getAutores().stream().map(autor -> {
                    AutorDTO autorDTO = new AutorDTO();
                    autorDTO.setIdAutor(autor.getIdAutor());
                    autorDTO.setNombre(autor.getNombre());
                    autorDTO.setApellido(autor.getApellido());
                    return autorDTO;
                }).collect(Collectors.toList());

        List<String> generos = libro.getGeneros() == null
                ? List.of()
                : libro.getGeneros().stream()
                        .map(Genero::getNombreGen)
                        .filter(Objects::nonNull)
                        .collect(Collectors.toList());

        Double valoracion = lecturaRepository.obtenerValoracionPromedio(libro.getIdLibro());
        Double valoracionRedondeada = valoracion != null ? Math.round(valoracion * 100.0) / 100.0 : null;

        return new LibroClubMesDTO(
                libro.getIdLibro(),
                libro.getTitulo(),
                libro.getUrlPortada(),
                autores,
                generos,
                valoracionRedondeada
        );
    }

    private ClubListadoDTO convertirAListadoDTO(Club club) {
        Integer adminId = club.getAdmin() != null ? club.getAdmin().getIdUsuario() : null;
        Long cantidadMiembros = contarMiembrosTotales(club.getIdClub(), adminId);

        return new ClubListadoDTO(
                club.getIdClub(),
                club.getNombreClub(),
                club.getDescrip(),
                club.getGenero() != null ? club.getGenero().getNombreGen() : null,
                cantidadMiembros,
                club.isPrivado()
        );
    }
}

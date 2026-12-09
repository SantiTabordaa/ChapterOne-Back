package com.utn.chapterone.services;

import com.utn.chapterone.dto.Libro.LibroBasicoDTO;
import com.utn.chapterone.dto.club.ClubDetalleDTO;
import com.utn.chapterone.dto.club.ClubListadoDTO;
import com.utn.chapterone.dto.PosteoClubDTO.PosteoClubDTO;
import com.utn.chapterone.dto.usuario.UsuarioDTO;
import com.utn.chapterone.entities.Club;
import com.utn.chapterone.entities.HistorialClub;
import com.utn.chapterone.entities.PosteoClub;
import com.utn.chapterone.repositories.ClubRepository;
import com.utn.chapterone.repositories.HistorialClubRepository;
import com.utn.chapterone.repositories.PosteoClubRepository;
import com.utn.chapterone.repositories.SolicitudRepository;
import com.utn.chapterone.repositories.UsuarioRepository;
import com.utn.chapterone.security.AuthorizationService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class ClubService {

    private final ClubRepository clubRepository;
    private final SolicitudRepository solicitudRepository;
    private final UsuarioRepository usuarioRepository;
    private final AuthorizationService authz;

    public ClubService(
            ClubRepository clubRepository,
            SolicitudRepository solicitudRepository,
            UsuarioRepository usuarioRepository,
            AuthorizationService authz
    ) {
        this.clubRepository = clubRepository;
        this.solicitudRepository = solicitudRepository;
        this.usuarioRepository = usuarioRepository;
        this.authz = authz;
    }

    @Autowired
    private HistorialClubRepository historialClubRepository;

    @Autowired
    private PosteoClubRepository posteoClubRepository;

    public List<Club> obtenerTodos() {
        return clubRepository.findAll();
    }

    public Club obtenerPorId(Integer id) {
        return clubRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Club no encontrado"));
    }

    @Transactional(readOnly = true)
    public ClubDetalleDTO obtenerDetalle(Integer id) {
        Club club = clubRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Club no encontrado"));

        ClubDetalleDTO dto = new ClubDetalleDTO();
        dto.setIdClub(club.getIdClub());
        dto.setNombreClub(club.getNombreClub());
        dto.setDescripcion(club.getDescrip());
        dto.setGenero(club.getGenero() != null ? club.getGenero().getNombreGen() : null);
        dto.setEsPrivado(club.isPrivado());
        dto.setCantidadUsuarios(solicitudRepository.contarIntegrantesAceptadosPorClub(id));
        dto.setAdmin(new UsuarioDTO(
            club.getAdmin().getIdUsuario(),
            club.getAdmin().getNombre(),
            club.getAdmin().getApellido(),
            club.getAdmin().getUsername()
        ));

        historialClubRepository.findFirstByClubIdClubOrderByIdHistorialDesc(id)
            .ifPresent(h -> {
                dto.setMesAnio(h.getMesAnio());
                LibroBasicoDTO libroDto = new LibroBasicoDTO(
                    h.getLibro().getIdLibro(),
                    h.getLibro().getTitulo(),
                    h.getLibro().getUrlPortada()
                );
                libroDto.setAutores(
                    h.getLibro().getAutores().stream()
                        .map(a -> a.getNombre() + " " + a.getApellido())
                        .collect(Collectors.joining(", "))
                );
                dto.setLibroMes(libroDto);
            });

        dto.setPosteos(posteoClubRepository.findByClubIdClub(id).stream()
            .map(this::convertirAPosteoDto)
            .collect(Collectors.toList()));

        return dto;
    }

    private PosteoClubDTO convertirAPosteoDto(PosteoClub posteo) {
        return new PosteoClubDTO(
            posteo.getIdPosteo(),
            posteo.getContenido(),
            posteo.getFechaHoraCreacion(),
            new UsuarioDTO(
                posteo.getUsuario().getIdUsuario(),
                posteo.getUsuario().getNombre(),
                posteo.getUsuario().getApellido(),
                posteo.getUsuario().getUsername()
            )
        );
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

    private ClubListadoDTO convertirAListadoDTO(Club club) {
        Long cantidadIntegrantes = solicitudRepository.contarIntegrantesAceptadosPorClub(club.getIdClub());

        return new ClubListadoDTO(
                club.getIdClub(),
                club.getNombreClub(),
                club.getDescrip(),
                club.getGenero() != null ? club.getGenero().getNombreGen() : null,
                cantidadIntegrantes,
                club.isPrivado()
        );
    }
}
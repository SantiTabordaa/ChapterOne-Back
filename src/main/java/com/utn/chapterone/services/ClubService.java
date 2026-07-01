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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class ClubService {

    @Autowired
    private ClubRepository clubRepository;

    @Autowired
    private SolicitudRepository solicitudRepository;

    @Autowired
    private HistorialClubRepository historialClubRepository;

    @Autowired
    private PosteoClubRepository posteoClubRepository;

    public List<Club> obtenerTodos() {
        return clubRepository.findAll();
    }

    public Club obtenerPorId(Integer id) {
        return clubRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Club no encontrado"));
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
        return clubRepository.save(club);
    }

    public Club actualizar(Integer id, Club clubActualizado) {
        Club club = clubRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Club no encontrado"));
        
        club.setNombreClub(clubActualizado.getNombreClub());
        club.setDescrip(clubActualizado.getDescrip());
        club.setGenero(clubActualizado.getGenero());
        club.setAdmin(clubActualizado.getAdmin());
        club.setPrivado(clubActualizado.isPrivado());
        
        return clubRepository.save(club);
    }

    public void eliminar(Integer id) {
        clubRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Club no encontrado"));
        
        clubRepository.deleteById(id);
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
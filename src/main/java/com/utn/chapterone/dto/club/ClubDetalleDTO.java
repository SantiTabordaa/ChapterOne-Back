package com.utn.chapterone.dto.club;

import com.utn.chapterone.dto.PosteoClubDTO.PosteoClubDTO;
import com.utn.chapterone.dto.usuario.UsuarioResumenDTO;

import java.util.List;

public class ClubDetalleDTO {

    private Integer idClub;
    private String nombreClub;
    private String descripcion;
    private Integer idGenero;
    private String genero;
    private Boolean esPrivado;
    private UsuarioResumenDTO admin;
    private Long cantidadMiembros;
    private Boolean esMiembro;
    private Boolean puedeGestionar;
    private Boolean puedeVerContenidoInterno;
    private Boolean puedeVerPosteos;
    private LibroClubMesDTO libroMes;
    private String mesAnio;
    private Double promedioClubLibroMes;
    private Long cantidadResenasClub;
    private List<PosteoClubDTO> posteos;
    private List<MiembroClubDTO> miembros;

    public ClubDetalleDTO() {
    }

    public Integer getIdClub() {
        return idClub;
    }

    public Integer getIdGenero() {
        return idGenero;
    }

    public void setIdGenero(Integer idGenero) {
        this.idGenero = idGenero;
    }

    public void setIdClub(Integer idClub) {
        this.idClub = idClub;
    }

    public String getNombreClub() {
        return nombreClub;
    }

    public void setNombreClub(String nombreClub) {
        this.nombreClub = nombreClub;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getGenero() {
        return genero;
    }

    public void setGenero(String genero) {
        this.genero = genero;
    }

    public Boolean getEsPrivado() {
        return esPrivado;
    }

    public void setEsPrivado(Boolean esPrivado) {
        this.esPrivado = esPrivado;
    }

    public UsuarioResumenDTO getAdmin() {
        return admin;
    }

    public void setAdmin(UsuarioResumenDTO admin) {
        this.admin = admin;
    }

    public Long getCantidadMiembros() {
        return cantidadMiembros;
    }

    public void setCantidadMiembros(Long cantidadMiembros) {
        this.cantidadMiembros = cantidadMiembros;
    }

    public Boolean getEsMiembro() {
        return esMiembro;
    }

    public void setEsMiembro(Boolean esMiembro) {
        this.esMiembro = esMiembro;
    }

    public Boolean getPuedeGestionar() {
        return puedeGestionar;
    }

    public void setPuedeGestionar(Boolean puedeGestionar) {
        this.puedeGestionar = puedeGestionar;
    }

    public Boolean getPuedeVerContenidoInterno() {
        return puedeVerContenidoInterno;
    }

    public void setPuedeVerContenidoInterno(Boolean puedeVerContenidoInterno) {
        this.puedeVerContenidoInterno = puedeVerContenidoInterno;
    }

    public Boolean getPuedeVerPosteos() {
        return puedeVerPosteos;
    }

    public void setPuedeVerPosteos(Boolean puedeVerPosteos) {
        this.puedeVerPosteos = puedeVerPosteos;
    }

    public LibroClubMesDTO getLibroMes() {
        return libroMes;
    }

    public void setLibroMes(LibroClubMesDTO libroMes) {
        this.libroMes = libroMes;
    }

    public String getMesAnio() {
        return mesAnio;
    }

    public void setMesAnio(String mesAnio) {
        this.mesAnio = mesAnio;
    }

    public Double getPromedioClubLibroMes() {
        return promedioClubLibroMes;
    }

    public void setPromedioClubLibroMes(Double promedioClubLibroMes) {
        this.promedioClubLibroMes = promedioClubLibroMes;
    }

    public Long getCantidadResenasClub() {
        return cantidadResenasClub;
    }

    public void setCantidadResenasClub(Long cantidadResenasClub) {
        this.cantidadResenasClub = cantidadResenasClub;
    }

    public List<PosteoClubDTO> getPosteos() {
        return posteos;
    }

    public void setPosteos(List<PosteoClubDTO> posteos) {
        this.posteos = posteos;
    }

    public List<MiembroClubDTO> getMiembros() {
        return miembros;
    }

    public void setMiembros(List<MiembroClubDTO> miembros) {
        this.miembros = miembros;
    }
}

package com.utn.chapterone.dto.club;

import com.utn.chapterone.dto.Libro.LibroBasicoDTO;
import com.utn.chapterone.dto.usuario.UsuarioDTO;
import java.util.List;
import com.utn.chapterone.dto.PosteoClubDTO.PosteoClubDTO;

public class ClubDetalleDTO {

        private Integer idClub;
        private String nombreClub;
        private String descripcion; 
        private String genero;
        private Boolean esPrivado;
        private UsuarioDTO admin;
        private Long cantidadUsuarios;
        private LibroBasicoDTO libroMes;
        private String mesAnio;
        private List<PosteoClubDTO> posteos;


        public Integer getIdClub() {
            return idClub;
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
        public UsuarioDTO getAdmin() {
            return admin;
        }
        public void setAdmin(UsuarioDTO admin) {
            this.admin = admin;
        }
        public Long getCantidadUsuarios() {
            return cantidadUsuarios;
        }
        public void setCantidadUsuarios(Long cantidadUsuarios) {
            this.cantidadUsuarios = cantidadUsuarios;
        }
        public LibroBasicoDTO getLibroMes() {
            return libroMes;
        }
        public void setLibroMes(LibroBasicoDTO libroMes) {
            this.libroMes = libroMes;
        }
        public String getMesAnio() {
            return mesAnio;
        }
        public void setMesAnio(String mesAnio) {
            this.mesAnio = mesAnio;
        }
        public List<PosteoClubDTO> getPosteos() {
            return posteos;
        }
        public void setPosteos(List<PosteoClubDTO> posteos) {
            this.posteos = posteos;
        } 

    public ClubDetalleDTO(Integer idClub, String nombreClub, String descripcion, String genero, Boolean esPrivado, Integer idUsuarioCreador, UsuarioDTO admin, Long cantidadUsuarios, LibroBasicoDTO libroMes, String mesAnio, List<PosteoClubDTO> posteos) {
        this.idClub = idClub;
        this.nombreClub = nombreClub;
        this.descripcion = descripcion;
        this.genero = genero;
        this.esPrivado = esPrivado;
        this.admin = admin;
        this.cantidadUsuarios = cantidadUsuarios;
        this.libroMes = libroMes;
        this.mesAnio = mesAnio;
        this.posteos = posteos;
    }
    public ClubDetalleDTO() {
    }

    
    
}

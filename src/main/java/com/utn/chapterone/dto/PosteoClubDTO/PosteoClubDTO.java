package com.utn.chapterone.dto.PosteoClubDTO;

import java.time.LocalDateTime;

import com.utn.chapterone.dto.usuario.UsuarioDTO;

public class PosteoClubDTO {

    private Integer idPosteo;
    private String contenido;
    private LocalDateTime fechaHoraCreacion;
    private UsuarioDTO usuario;
    public Integer getIdPosteo() {
        return idPosteo;
    }
    public void setIdPosteo(Integer idPosteo) {
        this.idPosteo = idPosteo;
    }
    public String getContenido() {
        return contenido;
    }
    public void setContenido(String contenido) {
        this.contenido = contenido;
    }
    public LocalDateTime getFechaHoraCreacion() {
        return fechaHoraCreacion;
    }
    public void setFechaHoraCreacion(LocalDateTime fechaHoraCreacion) {
        this.fechaHoraCreacion = fechaHoraCreacion;
    }
    public UsuarioDTO getUsuario() {
        return usuario;
    }
    public void setUsuario(UsuarioDTO usuario) {
        this.usuario = usuario;
    }


    public PosteoClubDTO(Integer idPosteo, String contenido, LocalDateTime fechaHoraCreacion, UsuarioDTO usuario) {
        this.idPosteo = idPosteo;
        this.contenido = contenido;
        this.fechaHoraCreacion = fechaHoraCreacion;
        this.usuario = usuario;
    }

    public PosteoClubDTO() {
    }

}





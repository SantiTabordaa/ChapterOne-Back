package com.utn.chapterone.dto.PosteoClubDTO;

import com.utn.chapterone.dto.usuario.UsuarioResumenDTO;

import java.time.LocalDateTime;

public class PosteoClubDTO {

    private Integer idPosteo;
    private Integer idClub;
    private String nombreClub;
    private String contenido;
    private LocalDateTime fechaHoraCreacion;
    private LocalDateTime fechaModificado;
    private UsuarioResumenDTO usuario;
    private Boolean denunciado;
    private String motivoDenuncia;

    public PosteoClubDTO() {
    }

    public PosteoClubDTO(
            Integer idPosteo,
            String contenido,
            LocalDateTime fechaHoraCreacion,
            UsuarioResumenDTO usuario
    ) {
        this(idPosteo, contenido, fechaHoraCreacion, null, usuario);
    }

    public PosteoClubDTO(
            Integer idPosteo,
            String contenido,
            LocalDateTime fechaHoraCreacion,
            LocalDateTime fechaModificado,
            UsuarioResumenDTO usuario
    ) {
        this.idPosteo = idPosteo;
        this.contenido = contenido;
        this.fechaHoraCreacion = fechaHoraCreacion;
        this.fechaModificado = fechaModificado;
        this.usuario = usuario;
    }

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

    public LocalDateTime getFechaModificado() {
        return fechaModificado;
    }

    public void setFechaModificado(LocalDateTime fechaModificado) {
        this.fechaModificado = fechaModificado;
    }

    public UsuarioResumenDTO getUsuario() {
        return usuario;
    }

    public void setUsuario(UsuarioResumenDTO usuario) {
        this.usuario = usuario;
    }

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

    public Boolean getDenunciado() {
        return denunciado;
    }

    public void setDenunciado(Boolean denunciado) {
        this.denunciado = denunciado;
    }

    public String getMotivoDenuncia() {
        return motivoDenuncia;
    }

    public void setMotivoDenuncia(String motivoDenuncia) {
        this.motivoDenuncia = motivoDenuncia;
    }
}

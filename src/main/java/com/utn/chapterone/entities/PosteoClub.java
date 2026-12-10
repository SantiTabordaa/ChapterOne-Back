package com.utn.chapterone.entities;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "posteos_club")
public class PosteoClub {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer idPosteo;

    @Column(nullable = false, length = 500)
    private String contenido;

    @Column(nullable = false)
    private LocalDateTime fechaHoraCreacion;

    private LocalDateTime fechaModificado;

    @ManyToOne
    @JoinColumn(name = "id_usuario")
    private Usuario usuario;

    @JsonIgnoreProperties({"posteos", "historialesClub", "solicitudes"})
    @ManyToOne
    @JoinColumn(name = "id_club")
    private Club club;

    private Boolean denunciado = false;

    @Column(length = 500)
    private String motivoDenuncia;

    public PosteoClub() {
    }

    public PosteoClub(String contenido, LocalDateTime fechaHoraCreacion, Usuario usuario, Club club) {
        this.contenido = contenido;
        this.fechaHoraCreacion = fechaHoraCreacion;
        this.usuario = usuario;
        this.club = club;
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

    public Usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
    }

    public Club getClub() {
        return club;
    }

    public void setClub(Club club) {
        this.club = club;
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

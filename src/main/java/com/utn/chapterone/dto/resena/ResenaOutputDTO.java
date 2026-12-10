package com.utn.chapterone.dto.resena;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.utn.chapterone.entities.Lectura;
import com.utn.chapterone.entities.Resena;
import com.utn.chapterone.entities.Usuario;

import java.time.LocalDate;

public class ResenaOutputDTO {

    private Integer idResena;
    private String contenido;
    private Double puntaje;
    private LocalDate fechaResena;
    private Integer idLectura;
    private Integer idLibro;
    private String tituloLibro;
    private Integer idUsuario;
    private String username;
    private String nombreUsuario;
    private String apellidoUsuario;
    private String urlFotoPerfil;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private Boolean denunciada;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String motivoDenuncia;

    public static ResenaOutputDTO fromEntity(Resena resena, boolean incluirDatosModeracion) {
        ResenaOutputDTO dto = new ResenaOutputDTO();
        dto.setIdResena(resena.getIdResena());
        dto.setContenido(resena.getContenido());
        dto.setPuntaje(resena.getPuntaje());
        dto.setFechaResena(resena.getFechaResena());
        if (incluirDatosModeracion) {
            dto.setDenunciada(Boolean.TRUE.equals(resena.getDenunciada()));
            dto.setMotivoDenuncia(resena.getMotivoDenuncia());
        } else {
            dto.setDenunciada(null);
            dto.setMotivoDenuncia(null);
        }

        Lectura lectura = resena.getLectura();
        if (lectura != null) {
            dto.setIdLectura(lectura.getIdLectura());
            if (lectura.getLibro() != null) {
                dto.setIdLibro(lectura.getLibro().getIdLibro());
                dto.setTituloLibro(lectura.getLibro().getTitulo());
            }
            if (lectura.getUsuario() != null) {
                Usuario u = lectura.getUsuario();
                dto.setIdUsuario(u.getIdUsuario());
                dto.setUsername(u.getUsername());
                dto.setNombreUsuario(u.getNombre());
                dto.setApellidoUsuario(u.getApellido());
                dto.setUrlFotoPerfil(u.getUrlFotoPerfil());
            }
        }

        return dto;
    }

    public Integer getIdResena() {
        return idResena;
    }

    public void setIdResena(Integer idResena) {
        this.idResena = idResena;
    }

    public String getContenido() {
        return contenido;
    }

    public void setContenido(String contenido) {
        this.contenido = contenido;
    }

    public Double getPuntaje() {
        return puntaje;
    }

    public void setPuntaje(Double puntaje) {
        this.puntaje = puntaje;
    }

    public LocalDate getFechaResena() {
        return fechaResena;
    }

    public void setFechaResena(LocalDate fechaResena) {
        this.fechaResena = fechaResena;
    }

    public Integer getIdLectura() {
        return idLectura;
    }

    public void setIdLectura(Integer idLectura) {
        this.idLectura = idLectura;
    }

    public Integer getIdLibro() {
        return idLibro;
    }

    public void setIdLibro(Integer idLibro) {
        this.idLibro = idLibro;
    }

    public String getTituloLibro() {
        return tituloLibro;
    }

    public void setTituloLibro(String tituloLibro) {
        this.tituloLibro = tituloLibro;
    }

    public Integer getIdUsuario() {
        return idUsuario;
    }

    public void setIdUsuario(Integer idUsuario) {
        this.idUsuario = idUsuario;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getNombreUsuario() {
        return nombreUsuario;
    }

    public void setNombreUsuario(String nombreUsuario) {
        this.nombreUsuario = nombreUsuario;
    }

    public String getApellidoUsuario() {
        return apellidoUsuario;
    }

    public void setApellidoUsuario(String apellidoUsuario) {
        this.apellidoUsuario = apellidoUsuario;
    }

    public String getUrlFotoPerfil() {
        return urlFotoPerfil;
    }

    public void setUrlFotoPerfil(String urlFotoPerfil) {
        this.urlFotoPerfil = urlFotoPerfil;
    }

    public Boolean getDenunciada() {
        return denunciada;
    }

    public void setDenunciada(Boolean denunciada) {
        this.denunciada = denunciada;
    }

    public String getMotivoDenuncia() {
        return motivoDenuncia;
    }

    public void setMotivoDenuncia(String motivoDenuncia) {
        this.motivoDenuncia = motivoDenuncia;
    }
}

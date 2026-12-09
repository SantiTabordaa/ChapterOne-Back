package com.utn.chapterone.dto.club;

import com.utn.chapterone.entities.Usuario;

public abstract class PerfilUsuarioClubDTO {

    private Integer idUsuario;
    private String nombre;
    private String apellido;
    private String username;
    private String urlFotoPerfil;

    public void poblarDesde(Usuario usuario) {
        if (usuario == null) {
            return;
        }
        this.idUsuario = usuario.getIdUsuario();
        this.nombre = usuario.getNombre();
        this.apellido = usuario.getApellido();
        this.username = usuario.getUsername();
        this.urlFotoPerfil = usuario.getUrlFotoPerfil();
    }

    public Integer getIdUsuario() {
        return idUsuario;
    }

    public void setIdUsuario(Integer idUsuario) {
        this.idUsuario = idUsuario;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getApellido() {
        return apellido;
    }

    public void setApellido(String apellido) {
        this.apellido = apellido;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getUrlFotoPerfil() {
        return urlFotoPerfil;
    }

    public void setUrlFotoPerfil(String urlFotoPerfil) {
        this.urlFotoPerfil = urlFotoPerfil;
    }
}

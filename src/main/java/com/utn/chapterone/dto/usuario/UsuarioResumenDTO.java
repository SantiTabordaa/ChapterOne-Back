package com.utn.chapterone.dto.usuario;

import com.utn.chapterone.entities.Usuario;

public class UsuarioResumenDTO {

    private Integer idUsuario;
    private String nombre;
    private String apellido;
    private String username;
    private String urlFotoPerfil;

    public UsuarioResumenDTO() {
    }

    public UsuarioResumenDTO(
            Integer idUsuario,
            String nombre,
            String apellido,
            String username,
            String urlFotoPerfil
    ) {
        this.idUsuario = idUsuario;
        this.nombre = nombre;
        this.apellido = apellido;
        this.username = username;
        this.urlFotoPerfil = urlFotoPerfil;
    }

    public UsuarioResumenDTO(Usuario usuario) {
        if (usuario != null) {
            this.idUsuario = usuario.getIdUsuario();
            this.nombre = usuario.getNombre();
            this.apellido = usuario.getApellido();
            this.username = usuario.getUsername();
            this.urlFotoPerfil = usuario.getUrlFotoPerfil();
        }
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

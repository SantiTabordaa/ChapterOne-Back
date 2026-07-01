package com.utn.chapterone.dto.usuario;

import com.utn.chapterone.entities.Usuario;

public class UsuarioDTO {
    private Integer idUsuario;
    private String nombre;
    private String apellido;
    private String email;
    private String username;

    public UsuarioDTO() {
    }

    public UsuarioDTO(Integer idUsuario, String nombre, String apellido, String username) {
        this.idUsuario = idUsuario;
        this.nombre = nombre;
        this.apellido = apellido;
        this.username = username;
    }

    public UsuarioDTO(Usuario usuario) {
        if (usuario != null) {
            this.idUsuario = usuario.getIdUsuario();
            this.nombre = usuario.getNombre();
            this.apellido = usuario.getApellido();
            this.email = usuario.getEmail();
            this.username = usuario.getUsername();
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

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }
}

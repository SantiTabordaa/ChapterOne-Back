package com.utn.chapterone.dto.club;

import com.utn.chapterone.entities.Usuario;

public class MiembroClubDTO {

    private Integer idUsuario;
    private String nombre;
    private String apellido;
    private String username;
    private String urlFotoPerfil;
    private Boolean esAdminClub;

    public MiembroClubDTO() {
    }

    public MiembroClubDTO(Usuario usuario, boolean esAdminClub) {
        if (usuario != null) {
            this.idUsuario = usuario.getIdUsuario();
            this.nombre = usuario.getNombre();
            this.apellido = usuario.getApellido();
            this.username = usuario.getUsername();
            this.urlFotoPerfil = usuario.getUrlFotoPerfil();
        }
        this.esAdminClub = esAdminClub;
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

    public Boolean getEsAdminClub() {
        return esAdminClub;
    }

    public void setEsAdminClub(Boolean esAdminClub) {
        this.esAdminClub = esAdminClub;
    }
}

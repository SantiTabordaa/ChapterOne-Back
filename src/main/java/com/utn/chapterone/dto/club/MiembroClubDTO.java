package com.utn.chapterone.dto.club;

import com.utn.chapterone.entities.Usuario;

import java.util.Date;

public class MiembroClubDTO {

    private Integer idUsuario;
    private String nombre;
    private String apellido;
    private String username;
    private String urlFotoPerfil;
    private String rol;
    private Date fechaUnion;
    private Boolean esAdminClub;
    private Boolean esAdministradorClub;

    public MiembroClubDTO() {
    }

    public MiembroClubDTO(Usuario usuario, boolean esAdminClub) {
        this(usuario, esAdminClub ? "administrador" : "miembro", null, esAdminClub);
    }

    public MiembroClubDTO(Usuario usuario, String rol, Date fechaUnion, boolean esAdminClub) {
        if (usuario != null) {
            this.idUsuario = usuario.getIdUsuario();
            this.nombre = usuario.getNombre();
            this.apellido = usuario.getApellido();
            this.username = usuario.getUsername();
            this.urlFotoPerfil = usuario.getUrlFotoPerfil();
        }
        this.rol = rol;
        this.fechaUnion = fechaUnion;
        this.esAdminClub = esAdminClub;
        this.esAdministradorClub = esAdminClub;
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

    public String getRol() {
        return rol;
    }

    public void setRol(String rol) {
        this.rol = rol;
    }

    public Date getFechaUnion() {
        return fechaUnion;
    }

    public void setFechaUnion(Date fechaUnion) {
        this.fechaUnion = fechaUnion;
    }

    public Boolean getEsAdminClub() {
        return esAdminClub;
    }

    public void setEsAdminClub(Boolean esAdminClub) {
        this.esAdminClub = esAdminClub;
    }

    public Boolean getEsAdministradorClub() {
        return esAdministradorClub;
    }

    public void setEsAdministradorClub(Boolean esAdministradorClub) {
        this.esAdministradorClub = esAdministradorClub;
    }
}

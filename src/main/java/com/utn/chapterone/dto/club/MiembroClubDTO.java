package com.utn.chapterone.dto.club;

import java.util.Date;

public class MiembroClubDTO extends PerfilUsuarioClubDTO {

    private String rol;
    private Date fechaUnion;
    private boolean esAdministradorClub;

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

    public boolean isEsAdministradorClub() {
        return esAdministradorClub;
    }

    public void setEsAdministradorClub(boolean esAdministradorClub) {
        this.esAdministradorClub = esAdministradorClub;
    }
}

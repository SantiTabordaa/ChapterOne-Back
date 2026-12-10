package com.utn.chapterone.dto.solicitud;

import com.utn.chapterone.dto.club.PerfilUsuarioClubDTO;

import java.util.Date;

public class SolicitudPendienteDTO extends PerfilUsuarioClubDTO {

    private Integer idSolicitud;
    private Integer idClub;
    private String estado;
    private Date fechaSolicitud;

    public Integer getIdSolicitud() {
        return idSolicitud;
    }

    public void setIdSolicitud(Integer idSolicitud) {
        this.idSolicitud = idSolicitud;
    }

    public Integer getIdClub() {
        return idClub;
    }

    public void setIdClub(Integer idClub) {
        this.idClub = idClub;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public Date getFechaSolicitud() {
        return fechaSolicitud;
    }

    public void setFechaSolicitud(Date fechaSolicitud) {
        this.fechaSolicitud = fechaSolicitud;
    }
}

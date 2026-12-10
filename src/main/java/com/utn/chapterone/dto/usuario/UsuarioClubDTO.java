package com.utn.chapterone.dto.usuario;

import com.utn.chapterone.entities.Club;

import java.util.Objects;

public class UsuarioClubDTO {
    private Integer idClub;
    private String nombreClub;
    private String descripcion;
    private String genero;
    private Boolean privado;
    private boolean esAdministradorClub;

    public UsuarioClubDTO() {}

    public UsuarioClubDTO(Club club, Integer idUsuario) {
        if (club != null) {
            this.idClub = club.getIdClub();
            this.nombreClub = club.getNombreClub();
            this.descripcion = club.getDescrip();
            this.genero = club.getGenero() != null ? club.getGenero().getNombreGen() : null;
            this.privado = Boolean.TRUE.equals(club.getPrivado());
            this.esAdministradorClub = club.getAdmin() != null
                    && Objects.equals(club.getAdmin().getIdUsuario(), idUsuario);
        }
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

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getGenero() {
        return genero;
    }

    public void setGenero(String genero) {
        this.genero = genero;
    }

    public Boolean getPrivado() {
        return privado;
    }

    public void setPrivado(Boolean privado) {
        this.privado = privado;
    }

    public boolean isEsAdministradorClub() {
        return esAdministradorClub;
    }

    public void setEsAdministradorClub(boolean esAdministradorClub) {
        this.esAdministradorClub = esAdministradorClub;
    }
}

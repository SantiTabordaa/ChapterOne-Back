package com.utn.chapterone.dto.PosteoClubDTO;

public class PosteoClubInputDTO {

    private Integer idClub;
    private String contenido;

    public PosteoClubInputDTO() {
    }

    public PosteoClubInputDTO(Integer idClub, String contenido) {
        this.idClub = idClub;
        this.contenido = contenido;
    }

    public Integer getIdClub() {
        return idClub;
    }

    public void setIdClub(Integer idClub) {
        this.idClub = idClub;
    }

    public String getContenido() {
        return contenido;
    }

    public void setContenido(String contenido) {
        this.contenido = contenido;
    }
}

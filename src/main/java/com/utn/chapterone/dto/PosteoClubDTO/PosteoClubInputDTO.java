package com.utn.chapterone.dto.PosteoClubDTO;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class PosteoClubInputDTO {

    private Integer idClub;

    @NotBlank(message = "El contenido del posteo no puede estar vacío.")
    @Size(max = 500, message = "El posteo no puede superar los 500 caracteres.")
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

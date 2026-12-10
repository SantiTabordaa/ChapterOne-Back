package com.utn.chapterone.dto.club;

import jakarta.validation.constraints.NotNull;

public class LibroMesInputDTO {

    @NotNull(message = "El libro del mes es obligatorio")
    private Integer idLibro;

    private String mesAnio;

    public Integer getIdLibro() {
        return idLibro;
    }

    public void setIdLibro(Integer idLibro) {
        this.idLibro = idLibro;
    }

    public String getMesAnio() {
        return mesAnio;
    }

    public void setMesAnio(String mesAnio) {
        this.mesAnio = mesAnio;
    }
}

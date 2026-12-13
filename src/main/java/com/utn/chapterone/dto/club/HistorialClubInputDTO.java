package com.utn.chapterone.dto.club;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public class HistorialClubInputDTO {

    public static final String MES_ANIO_REGEX = "\\d{4}-(0[1-9]|1[0-2])";

    @NotNull(message = "El club es obligatorio")
    private Integer idClub;

    @NotNull(message = "El libro es obligatorio")
    private Integer idLibro;

    @NotBlank(message = "El período (YYYY-MM) es obligatorio")
    @Pattern(regexp = MES_ANIO_REGEX, message = "El formato de mes y año debe ser YYYY-MM")
    private String mesAnio;

    public HistorialClubInputDTO() {
    }

    public HistorialClubInputDTO(Integer idClub, Integer idLibro, String mesAnio) {
        this.idClub = idClub;
        this.idLibro = idLibro;
        this.mesAnio = mesAnio;
    }

    public Integer getIdClub() {
        return idClub;
    }

    public void setIdClub(Integer idClub) {
        this.idClub = idClub;
    }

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

package com.utn.chapterone.dto.club;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class ClubInputDTO {

    @NotBlank(message = "El nombre del club es obligatorio")
    @Size(max = 100, message = "El nombre del club no puede superar los 100 caracteres")
    private String nombreClub;

    @Size(max = 200, message = "La descripción no puede superar los 200 caracteres")
    private String descripcion;

    @NotNull(message = "El género del club es obligatorio")
    private Integer idGenero;

    private Boolean esPrivado = false;

    private Integer idLibroMes;

    private String mesAnio;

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

    public Integer getIdGenero() {
        return idGenero;
    }

    public void setIdGenero(Integer idGenero) {
        this.idGenero = idGenero;
    }

    public Boolean getEsPrivado() {
        return esPrivado;
    }

    public void setEsPrivado(Boolean esPrivado) {
        this.esPrivado = esPrivado;
    }

    public Integer getIdLibroMes() {
        return idLibroMes;
    }

    public void setIdLibroMes(Integer idLibroMes) {
        this.idLibroMes = idLibroMes;
    }

    public String getMesAnio() {
        return mesAnio;
    }

    public void setMesAnio(String mesAnio) {
        this.mesAnio = mesAnio;
    }
}

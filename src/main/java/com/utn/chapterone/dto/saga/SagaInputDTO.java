package com.utn.chapterone.dto.saga;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class SagaInputDTO {

    @NotBlank(message = "El nombre de la saga es obligatorio")
    @Size(max = 100, message = "El nombre de la saga no puede superar los 100 caracteres")
    private String nombre;

    public SagaInputDTO() {
    }

    public SagaInputDTO(String nombre) {
        this.nombre = nombre;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }
}

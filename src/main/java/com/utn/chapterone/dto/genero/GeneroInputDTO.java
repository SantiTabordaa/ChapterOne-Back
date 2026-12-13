package com.utn.chapterone.dto.genero;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class GeneroInputDTO {

    @NotBlank(message = "El nombre del género es obligatorio")
    @Size(max = 80, message = "El nombre del género no puede superar los 80 caracteres")
    private String nombreGen;

    public GeneroInputDTO() {
    }

    public GeneroInputDTO(String nombreGen) {
        this.nombreGen = nombreGen;
    }

    public String getNombreGen() {
        return nombreGen;
    }

    public void setNombreGen(String nombreGen) {
        this.nombreGen = nombreGen;
    }
}

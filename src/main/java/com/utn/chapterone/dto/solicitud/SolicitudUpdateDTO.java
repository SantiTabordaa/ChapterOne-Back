package com.utn.chapterone.dto.solicitud;

import jakarta.validation.constraints.NotBlank;

public class SolicitudUpdateDTO {

    @NotBlank(message = "El estado de la solicitud es obligatorio.")
    private String estado;

    private String rol;

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public String getRol() {
        return rol;
    }

    public void setRol(String rol) {
        this.rol = rol;
    }
}

package com.utn.chapterone.dto.PosteoClubDTO;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class DenunciaInputDTO {

    @NotBlank(message = "El motivo de denuncia es obligatorio.")
    @Size(max = 500, message = "El motivo de denuncia no puede superar los 500 caracteres.")
    private String motivo;

    public DenunciaInputDTO() {
    }

    public DenunciaInputDTO(String motivo) {
        this.motivo = motivo;
    }

    public String getMotivo() {
        return motivo;
    }

    public void setMotivo(String motivo) {
        this.motivo = motivo;
    }
}

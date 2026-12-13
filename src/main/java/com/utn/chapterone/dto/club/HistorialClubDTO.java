package com.utn.chapterone.dto.club;

public class HistorialClubDTO {

    private Integer idHistorial;
    private Integer idClub;
    private String nombreClub;
    private Integer idLibro;
    private String tituloLibro;
    private String mesAnio;

    public HistorialClubDTO() {
    }

    public HistorialClubDTO(
            Integer idHistorial,
            Integer idClub,
            String nombreClub,
            Integer idLibro,
            String tituloLibro,
            String mesAnio
    ) {
        this.idHistorial = idHistorial;
        this.idClub = idClub;
        this.nombreClub = nombreClub;
        this.idLibro = idLibro;
        this.tituloLibro = tituloLibro;
        this.mesAnio = mesAnio;
    }

    public Integer getIdHistorial() {
        return idHistorial;
    }

    public void setIdHistorial(Integer idHistorial) {
        this.idHistorial = idHistorial;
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

    public Integer getIdLibro() {
        return idLibro;
    }

    public void setIdLibro(Integer idLibro) {
        this.idLibro = idLibro;
    }

    public String getTituloLibro() {
        return tituloLibro;
    }

    public void setTituloLibro(String tituloLibro) {
        this.tituloLibro = tituloLibro;
    }

    public String getMesAnio() {
        return mesAnio;
    }

    public void setMesAnio(String mesAnio) {
        this.mesAnio = mesAnio;
    }
}

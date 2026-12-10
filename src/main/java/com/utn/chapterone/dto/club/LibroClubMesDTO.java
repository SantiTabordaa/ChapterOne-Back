package com.utn.chapterone.dto.club;

import com.utn.chapterone.dto.autor.AutorDTO;

import java.util.List;

public class LibroClubMesDTO {

    private Integer idLibro;
    private String titulo;
    private String urlPortada;
    private List<AutorDTO> autores;
    private List<String> generos;
    private Double valoracionGeneral;

    public LibroClubMesDTO() {
    }

    public LibroClubMesDTO(
            Integer idLibro,
            String titulo,
            String urlPortada,
            List<AutorDTO> autores,
            List<String> generos,
            Double valoracionGeneral
    ) {
        this.idLibro = idLibro;
        this.titulo = titulo;
        this.urlPortada = urlPortada;
        this.autores = autores;
        this.generos = generos;
        this.valoracionGeneral = valoracionGeneral;
    }

    public Integer getIdLibro() {
        return idLibro;
    }

    public void setIdLibro(Integer idLibro) {
        this.idLibro = idLibro;
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    public String getUrlPortada() {
        return urlPortada;
    }

    public void setUrlPortada(String urlPortada) {
        this.urlPortada = urlPortada;
    }

    public List<AutorDTO> getAutores() {
        return autores;
    }

    public void setAutores(List<AutorDTO> autores) {
        this.autores = autores;
    }

    public List<String> getGeneros() {
        return generos;
    }

    public void setGeneros(List<String> generos) {
        this.generos = generos;
    }

    public Double getValoracionGeneral() {
        return valoracionGeneral;
    }

    public void setValoracionGeneral(Double valoracionGeneral) {
        this.valoracionGeneral = valoracionGeneral;
    }
}

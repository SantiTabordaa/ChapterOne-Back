package com.utn.chapterone.dto.Libro;

public class LibroBasicoDTO {
    private Integer idLibro;
    private String titulo;
    private String Autores;
    private String urlPortada;

    // Getters y Setters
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

    public String getAutores() {
        return Autores;
    }

    public void setAutores(String Autores) {
        this.Autores = Autores;
    }

    public String getUrlPortada() {
        return urlPortada;
    }

    public void setUrlPortada(String urlPortada) {
        this.urlPortada = urlPortada;
    }
    

    public LibroBasicoDTO(Integer idLibro, String titulo, String urlPortada) {
        this.idLibro = idLibro;
        this.titulo = titulo;
        this.urlPortada = urlPortada;
    }

    public LibroBasicoDTO() {
    }

}

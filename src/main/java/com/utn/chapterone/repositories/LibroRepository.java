package com.utn.chapterone.repositories;

import com.utn.chapterone.entities.Libro;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface LibroRepository extends JpaRepository<Libro, Integer> {

    @Query("""
            SELECT DISTINCT l FROM Libro l
            LEFT JOIN l.generos g
            LEFT JOIN l.autores a
            WHERE (:generoId IS NULL OR g.idGenero = :generoId)
              AND (:generoNombre IS NULL OR LOWER(g.nombreGen) = LOWER(:generoNombre))
              AND (:q IS NULL
                   OR LOWER(l.titulo) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(a.nombre) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(a.apellido) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(CONCAT(COALESCE(a.nombre, ''), ' ', COALESCE(a.apellido, ''))) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(a.pseudonimo) LIKE LOWER(CONCAT('%', :q, '%')))
            ORDER BY l.titulo ASC
            """)
    List<Libro> buscarConFiltros(
            @Param("generoId") Integer generoId,
            @Param("generoNombre") String generoNombre,
            @Param("q") String q
    );

    boolean existsBySaga_IdSaga(Integer idSaga);
}

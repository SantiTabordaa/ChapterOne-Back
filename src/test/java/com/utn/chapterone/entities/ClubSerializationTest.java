package com.utn.chapterone.entities;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ClubSerializationTest {

    private ObjectMapper createMapper() {
        return JsonMapper.builder().build();
    }

    @Test
    void serializarClubConRelacionesBidireccionalesProduceJsonValido() throws Exception {
        Usuario admin = new Usuario();
        admin.setIdUsuario(1);
        admin.setNombre("Ana");
        admin.setApellido("Lopez");
        admin.setUsername("ana.admin");

        Genero genero = new Genero();
        genero.setIdGenero(1);
        genero.setNombreGen("Fantasia");

        Club club = new Club();
        club.setIdClub(1);
        club.setNombreClub("Club Fantasia");
        club.setDescrip("Lecturas de fantasia");
        club.setAdmin(admin);
        club.setGenero(genero);
        club.setPrivado(true);

        // Ciclo 1: Club <-> Genero
        genero.setClubes(List.of(club));

        // Ciclo 2: Club <-> PosteoClub
        PosteoClub posteo = new PosteoClub("Bienvenidos", LocalDateTime.of(2026, 4, 5, 10, 0), admin, club);
        posteo.setIdPosteo(1);
        club.setPosteos(List.of(posteo));

        // Ciclos 3, 4 y 5: Club <-> HistorialClub <-> Libro <-> Autor / Genero
        Autor autor = new Autor();
        autor.setIdAutor(5);
        autor.setNombre("Laura");
        autor.setApellido("Gallego");

        Saga saga = new Saga(1, "Cronicas de la Torre");

        Libro libro = new Libro();
        libro.setIdLibro(5);
        libro.setTitulo("La Torre de Marfil");
        libro.setSaga(saga);
        libro.setAutores(List.of(autor));
        libro.setGeneros(List.of(genero));

        autor.setLibros(List.of(libro));
        genero.setLibros(List.of(libro));

        HistorialClub historial = new HistorialClub(club, libro, "2026-04");
        historial.setIdHistorial(1);
        libro.setHistorialesLibro(List.of(historial));
        club.setHistorialesClub(List.of(historial));

        ObjectMapper mapper = createMapper();
        String json = mapper.writeValueAsString(club);

        JsonNode root = mapper.readTree(json);
        assertEquals(1, root.get("idClub").asInt());
        assertEquals("Club Fantasia", root.get("nombreClub").asText());
        assertTrue(root.get("privado").asBoolean());
        assertEquals("Fantasia", root.get("genero").get("nombreGen").asText());
        assertEquals(1, root.get("posteos").size());
        assertEquals(1, root.get("historialesClub").size());
        assertEquals("La Torre de Marfil", root.get("historialesClub").get(0).get("libro").get("titulo").asText());
    }

    @Test
    void deserializarPosteoYHistorialConservaReferenciaAlClub() throws Exception {
        ObjectMapper mapper = createMapper();

        Club soloClub = mapper.readValue("{\"idClub\":9}", Club.class);
        assertEquals(9, soloClub.getIdClub());

        PosteoClub posteo = mapper.readValue(
                "{\"contenido\":\"Hola club\",\"club\":{\"idClub\":1}}",
                PosteoClub.class
        );
        assertNotNull(posteo.getClub());
        assertEquals(1, posteo.getClub().getIdClub());

        HistorialClub historial = mapper.readValue(
                "{\"mesAnio\":\"2026-05\",\"club\":{\"idClub\":2},\"libro\":{\"idLibro\":5}}",
                HistorialClub.class
        );
        assertNotNull(historial.getClub());
        assertEquals(2, historial.getClub().getIdClub());
        assertNotNull(historial.getLibro());
        assertEquals(5, historial.getLibro().getIdLibro());
    }
}

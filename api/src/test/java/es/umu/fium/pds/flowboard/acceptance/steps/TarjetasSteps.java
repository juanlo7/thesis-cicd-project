package es.umu.fium.pds.flowboard.acceptance.steps;

import com.fasterxml.jackson.databind.JsonNode;
import es.umu.fium.pds.flowboard.acceptance.apoyo.ClienteApi;
import es.umu.fium.pds.flowboard.adapters.rest.dto.request.board.CreateTaskCardRequestDTO;
import es.umu.fium.pds.flowboard.adapters.rest.dto.request.board.MoveCardRequestDTO;
import io.cucumber.java.es.Cuando;
import io.cucumber.java.es.Entonces;
import io.cucumber.java.es.Y;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.stream.StreamSupport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Pasos sobre tarjetas: alta, movimiento entre listas y estado de completado. */
public class TarjetasSteps {

    private final ClienteApi api;

    @Autowired
    TarjetasSteps(ClienteApi api) {
        this.api = api;
    }

    @Y("{string} ha anadido la tarea {string} a su lista de trabajo")
    @Cuando("{string} anade la tarea {string} a su lista de trabajo")
    public void anade_la_tarea(String quien, String nombre) {
        api.post("/api/app/v1/boards/" + api.tablero() + "/lists/" + listaDeTrabajo() + "/cards/task",
                new CreateTaskCardRequestDTO(nombre, "Descripción", List.of(), List.of()));
    }

    @Cuando("{string} mueve la tarea {string} a la lista de completadas")
    public void mueve_la_tarea_a_completadas(String quien, String nombre) {
        api.post("/api/app/v1/boards/" + api.tablero() + "/cards/" + idDeTarjeta(nombre) + "/move",
                new MoveCardRequestDTO(listaDeTrabajo(), listaDeCompletadas()));
    }

    @Cuando("{string} devuelve la tarea {string} a su lista de trabajo")
    public void devuelve_la_tarea_a_trabajo(String quien, String nombre) {
        api.post("/api/app/v1/boards/" + api.tablero() + "/cards/" + idDeTarjeta(nombre) + "/move",
                new MoveCardRequestDTO(listaDeCompletadas(), listaDeTrabajo()));
    }

    @Entonces("la tarea {string} aparece como completada")
    public void la_tarea_aparece_completada(String nombre) {
        assertTrue(tarjeta(nombre).get("completed").asBoolean(),
                "La tarea '" + nombre + "' deberia estar completada");
    }

    @Entonces("la tarea {string} aparece como pendiente")
    public void la_tarea_aparece_pendiente(String nombre) {
        assertFalse(tarjeta(nombre).get("completed").asBoolean(),
                "La tarea '" + nombre + "' deberia estar pendiente");
    }

    @Y("la tarea {string} esta en la lista de completadas")
    public void la_tarea_esta_en_completadas(String nombre) {
        assertTrue(listaQueContiene(nombre).get("undroppable").asBoolean(),
                "La tarea '" + nombre + "' deberia estar en la lista de completadas");
    }

    @Y("la tarea {string} esta en su lista de trabajo")
    public void la_tarea_esta_en_trabajo(String nombre) {
        assertFalse(listaQueContiene(nombre).get("undroppable").asBoolean(),
                "La tarea '" + nombre + "' deberia estar en la lista de trabajo");
    }

    @Entonces("el tablero no tiene ninguna tarjeta llamada {string}")
    public void no_hay_tarjeta_llamada(String nombre) {
        refrescar();
        assertEquals(0, tarjetas().filter(c -> nombre.equals(c.get("name").asText())).count());
    }

    // ------------------------------------------------------------------ apoyo

    private void refrescar() {
        api.get("/api/app/v1/boards/" + api.tablero());
    }

    private String listaDeTrabajo() {
        refrescar();
        return listas().filter(l -> !l.get("undroppable").asBoolean()).findFirst().orElseThrow()
                .get("id").asText();
    }

    private String listaDeCompletadas() {
        refrescar();
        return listas().filter(l -> l.get("undroppable").asBoolean()).findFirst().orElseThrow()
                .get("id").asText();
    }

    private String idDeTarjeta(String nombre) {
        refrescar();
        return tarjeta(nombre).get("id").asText();
    }

    private JsonNode tarjeta(String nombre) {
        refrescar();
        return tarjetas().filter(c -> nombre.equals(c.get("name").asText())).findFirst()
                .orElseThrow(() -> new AssertionError("No hay ninguna tarjeta llamada '" + nombre + "'"));
    }

    private JsonNode listaQueContiene(String nombreDeTarjeta) {
        refrescar();
        return listas()
                .filter(l -> StreamSupport.stream(l.get("cards").spliterator(), false)
                        .anyMatch(c -> nombreDeTarjeta.equals(c.get("name").asText())))
                .findFirst()
                .orElseThrow(() -> new AssertionError(
                        "Ninguna lista contiene la tarjeta '" + nombreDeTarjeta + "'"));
    }

    private java.util.stream.Stream<JsonNode> listas() {
        return StreamSupport.stream(api.cuerpo().get("lists").spliterator(), false);
    }

    private java.util.stream.Stream<JsonNode> tarjetas() {
        return listas().flatMap(l -> StreamSupport.stream(l.get("cards").spliterator(), false));
    }
}

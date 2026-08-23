package es.umu.fium.pds.flowboard.acceptance.steps;

import com.fasterxml.jackson.databind.JsonNode;
import es.umu.fium.pds.flowboard.acceptance.apoyo.ClienteApi;
import es.umu.fium.pds.flowboard.adapters.rest.dto.request.board.AddTagRequestDTO;
import es.umu.fium.pds.flowboard.adapters.rest.dto.request.board.RenameTagRequestDTO;
import io.cucumber.java.es.Cuando;
import io.cucumber.java.es.Entonces;
import io.cucumber.java.es.Y;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.stream.StreamSupport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Pasos sobre etiquetas: alta, nombre unico, renombrado y borrado en cascada. */
public class EtiquetasSteps {

    private final ClienteApi api;

    @Autowired
    EtiquetasSteps(ClienteApi api) {
        this.api = api;
    }

    @Cuando("{string} crea la etiqueta {string}")
    @Y("{string} ha creado la etiqueta {string}")
    public void crea_la_etiqueta(String quien, String nombre) {
        api.post("/api/app/v1/boards/" + api.tablero() + "/tags",
                new AddTagRequestDTO(nombre, "#1F8A70"));
    }

    @Cuando("{string} intenta crear otra etiqueta llamada {string}")
    public void intenta_crear_otra_etiqueta(String quien, String nombre) {
        crea_la_etiqueta(quien, nombre);
    }

    @Cuando("{string} renombra la etiqueta {string} como {string}")
    public void renombra_la_etiqueta(String quien, String nombre, String nuevoNombre) {
        api.put("/api/app/v1/boards/" + api.tablero() + "/tags/" + idDeEtiqueta(nombre) + "/name",
                new RenameTagRequestDTO(nuevoNombre));
    }

    @Y("{string} ha puesto la etiqueta {string} a la tarea {string}")
    public void pone_la_etiqueta_a_la_tarea(String quien, String etiqueta, String tarea) {
        api.post("/api/app/v1/boards/" + api.tablero()
                + "/cards/" + idDeTarjeta(tarea) + "/tags/" + idDeEtiqueta(etiqueta), null);
    }

    @Cuando("{string} elimina la etiqueta {string}")
    public void elimina_la_etiqueta(String quien, String nombre) {
        api.delete("/api/app/v1/boards/" + api.tablero() + "/tags/" + idDeEtiqueta(nombre));
    }

    @Entonces("el tablero tiene {int} etiquetas")
    public void el_tablero_tiene_etiquetas(int cuantas) {
        refrescar();
        assertEquals(cuantas, api.cuerpo().get("tags").size());
    }

    @Y("existe una etiqueta llamada {string}")
    public void existe_una_etiqueta_llamada(String nombre) {
        refrescar();
        assertTrue(etiquetas().anyMatch(t -> nombre.equals(t.get("name").asText())),
                "No hay ninguna etiqueta llamada '" + nombre + "'");
    }

    @Y("la tarea {string} ya no lleva la etiqueta {string}")
    public void la_tarea_ya_no_lleva_la_etiqueta(String tarea, String etiqueta) {
        refrescar();
        JsonNode tarjeta = tarjetas()
                .filter(c -> tarea.equals(c.get("name").asText())).findFirst().orElseThrow();
        assertEquals(0, StreamSupport.stream(tarjeta.get("tagIds").spliterator(), false).count(),
                "La tarea '" + tarea + "' no deberia llevar ninguna etiqueta");
    }

    // ------------------------------------------------------------------ apoyo

    private void refrescar() {
        api.get("/api/app/v1/boards/" + api.tablero());
    }

    private String idDeEtiqueta(String nombre) {
        refrescar();
        return etiquetas().filter(t -> nombre.equals(t.get("name").asText())).findFirst()
                .orElseThrow(() -> new AssertionError("No hay ninguna etiqueta llamada '" + nombre + "'"))
                .get("id").asText();
    }

    private String idDeTarjeta(String nombre) {
        refrescar();
        return tarjetas().filter(c -> nombre.equals(c.get("name").asText())).findFirst()
                .orElseThrow(() -> new AssertionError("No hay ninguna tarjeta llamada '" + nombre + "'"))
                .get("id").asText();
    }

    private java.util.stream.Stream<JsonNode> etiquetas() {
        return StreamSupport.stream(api.cuerpo().get("tags").spliterator(), false);
    }

    private java.util.stream.Stream<JsonNode> tarjetas() {
        return StreamSupport.stream(api.cuerpo().get("lists").spliterator(), false)
                .flatMap(l -> StreamSupport.stream(l.get("cards").spliterator(), false));
    }
}

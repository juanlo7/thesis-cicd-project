package es.umu.fium.pds.flowboard.acceptance.steps;

import com.fasterxml.jackson.databind.JsonNode;
import es.umu.fium.pds.flowboard.acceptance.apoyo.ClienteApi;
import es.umu.fium.pds.flowboard.adapters.rest.dto.request.board.AddListRequestDTO;
import es.umu.fium.pds.flowboard.adapters.rest.dto.request.board.CreateBoardRequestDTO;
import io.cucumber.java.es.Cuando;
import io.cucumber.java.es.Dado;
import io.cucumber.java.es.Entonces;
import io.cucumber.java.es.Y;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.stream.StreamSupport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Pasos sobre el tablero: creacion, listas, bloqueo y permisos de lectura. */
public class TablerosSteps {

    private final ClienteApi api;

    @Autowired
    TablerosSteps(ClienteApi api) {
        this.api = api;
    }

    @Cuando("{string} crea el tablero {string}")
    @Dado("que {string} ha creado el tablero {string}")
    public void crea_el_tablero(String quien, String nombre) {
        api.post("/api/app/v1/boards", new CreateBoardRequestDTO(
                nombre, "Completadas", "Por hacer", 20L, 50L));
        assertEquals(201, api.estado(), "Crear un tablero deberia responder 201");
        api.recordarTablero(api.cuerpo().get("id").asText());
    }

    @Cuando("{string} anade la lista {string} con capacidad {int}")
    @Y("{string} ha anadido la lista {string} con capacidad {int}")
    public void anade_la_lista(String quien, String nombre, int capacidad) {
        api.post("/api/app/v1/boards/" + api.tablero() + "/lists",
                new AddListRequestDTO(nombre, (long) capacidad));
    }

    @Cuando("{string} intenta anadir la lista {string} con capacidad {int}")
    public void intenta_anadir_la_lista(String quien, String nombre, int capacidad) {
        anade_la_lista(quien, nombre, capacidad);
    }

    @Cuando("{string} bloquea el tablero")
    @Y("{string} ha bloqueado el tablero")
    public void bloquea_el_tablero(String quien) {
        api.post("/api/app/v1/boards/" + api.tablero() + "/lock", null);
        assertEquals(200, api.estado(), "Bloquear el tablero deberia responder 200");
    }

    @Cuando("{string} consulta el tablero")
    public void consulta_el_tablero(String quien) {
        api.get("/api/app/v1/boards/" + api.tablero());
    }

    @Cuando("{string} consulta sus tableros")
    public void consulta_sus_tableros(String quien) {
        api.get("/api/app/v1/boards");
    }

    // ------------------------------------------------------------------ comprobaciones

    @Entonces("el tablero tiene {int} listas")
    public void el_tablero_tiene_listas(int cuantas) {
        api.get("/api/app/v1/boards/" + api.tablero());
        assertEquals(cuantas, api.cuerpo().get("lists").size());
    }

    @Y("existe una lista llamada {string}")
    public void existe_una_lista_llamada(String titulo) {
        api.get("/api/app/v1/boards/" + api.tablero());
        assertTrue(nombresDeLista().anyMatch(titulo::equals),
                "No hay ninguna lista llamada '" + titulo + "'");
    }

    @Entonces("no existe ninguna lista llamada {string}")
    public void no_existe_ninguna_lista_llamada(String titulo) {
        api.get("/api/app/v1/boards/" + api.tablero());
        assertTrue(nombresDeLista().noneMatch(titulo::equals),
                "La lista '" + titulo + "' no deberia existir");
    }

    @Y("{string} es propietario del tablero")
    public void es_propietario_del_tablero(String quien) {
        api.get("/api/app/v1/boards/" + api.tablero());
        JsonNode cuerpo = api.cuerpo();
        String propietario = cuerpo.get("ownerId").asText();
        assertTrue(StreamSupport.stream(cuerpo.get("members").spliterator(), false)
                        .anyMatch(m -> m.get("userId").asText().equals(propietario)
                                && "OWNER".equals(m.get("role").asText())),
                "El propietario deberia figurar como miembro con rol OWNER");
    }

    @Y("el tablero esta activo")
    public void el_tablero_esta_activo() {
        api.get("/api/app/v1/boards/" + api.tablero());
        assertEquals("ACTIVE", api.cuerpo().get("state").asText());
    }

    @Entonces("el tablero esta bloqueado")
    public void el_tablero_esta_bloqueado() {
        api.get("/api/app/v1/boards/" + api.tablero());
        assertEquals("LOCKED", api.cuerpo().get("state").asText());
    }

    @Entonces("la respuesta tiene estado {int}")
    public void la_respuesta_tiene_estado(int esperado) {
        assertEquals(esperado, api.estado());
    }

    @Entonces("el listado devuelve {int} tableros")
    public void el_listado_devuelve_tableros(int cuantos) {
        assertEquals(cuantos, api.cuerpo().size());
    }

    private java.util.stream.Stream<String> nombresDeLista() {
        return StreamSupport.stream(api.cuerpo().get("lists").spliterator(), false)
                .map(lista -> lista.get("title").asText());
    }
}

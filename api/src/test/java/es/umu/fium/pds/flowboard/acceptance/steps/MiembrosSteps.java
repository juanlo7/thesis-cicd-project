package es.umu.fium.pds.flowboard.acceptance.steps;

import com.fasterxml.jackson.databind.JsonNode;
import es.umu.fium.pds.flowboard.acceptance.apoyo.ClienteApi;
import io.cucumber.java.es.Cuando;
import io.cucumber.java.es.Entonces;
import io.cucumber.java.es.Y;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.stream.StreamSupport;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Pasos sobre miembros: quien pertenece al tablero y con que rol. */
public class MiembrosSteps {

    private final ClienteApi api;
    private final AutenticacionSteps autenticacion;

    @Autowired
    MiembrosSteps(ClienteApi api, AutenticacionSteps autenticacion) {
        this.api = api;
        this.autenticacion = autenticacion;
    }

    @Cuando("{string} intenta degradar al propietario a lector")
    public void intenta_degradar_al_propietario(String quien) {
        api.put("/api/app/v1/boards/" + api.tablero() + "/members/" + propietario() + "/role",
                new es.umu.fium.pds.flowboard.adapters.rest.dto.request.board.ChangeRoleRequest("READER"));
    }

    @Cuando("{string} intenta eliminar al propietario del tablero")
    public void intenta_eliminar_al_propietario(String quien) {
        api.delete("/api/app/v1/boards/" + api.tablero() + "/members/" + propietario());
    }

    @Entonces("el propietario sigue siendo miembro con rol {string}")
    public void el_propietario_sigue_con_rol(String rol) {
        api.get("/api/app/v1/boards/" + api.tablero());
        String propietario = api.cuerpo().get("ownerId").asText();
        JsonNode miembro = miembros()
                .filter(m -> propietario.equals(m.get("userId").asText()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("El propietario ya no figura como miembro"));
        assertEquals(rol, miembro.get("role").asText());
    }

    @Y("el tablero tiene {int} miembros")
    public void el_tablero_tiene_miembros(int cuantos) {
        api.get("/api/app/v1/boards/" + api.tablero());
        assertEquals(cuantos, api.cuerpo().get("members").size());
    }

    private String propietario() {
        api.get("/api/app/v1/boards/" + api.tablero());
        return api.cuerpo().get("ownerId").asText();
    }

    private java.util.stream.Stream<JsonNode> miembros() {
        return StreamSupport.stream(api.cuerpo().get("members").spliterator(), false);
    }
}

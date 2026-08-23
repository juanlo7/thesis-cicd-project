package es.umu.fium.pds.flowboard.acceptance.steps;

import es.umu.fium.pds.flowboard.acceptance.apoyo.ClienteApi;
import io.cucumber.java.es.Cuando;
import io.cucumber.java.es.Dado;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.UUID;

/**
 * Pasos del contrato de seguridad de la API.
 *
 * Es la parte que la version anterior de estos escenarios no podia comprobar: entrando por el
 * puerto de entrada del dominio no existe ni token, ni filtro, ni codigo de estado. Aqui se
 * ejercita la cadena completa, que es donde vive la diferencia entre "no has iniciado sesion"
 * (401) y "no tienes permiso" (403) --distincion de la que depende el frontend para saber si debe
 * mandar al usuario a la pantalla de acceso o mostrarle un aviso--.
 */
public class SeguridadSteps {

    private final ClienteApi api;

    @Autowired
    SeguridadSteps(ClienteApi api) {
        this.api = api;
    }

    @Dado("una persona sin sesion iniciada")
    public void sin_sesion() {
        api.sinToken();
    }

    @Dado("una persona con un token corrupto")
    public void con_token_corrupto() {
        api.usarToken("esto.no.es.un.token");
    }

    @Cuando("consulta el listado de tableros")
    public void consulta_el_listado() {
        api.get("/api/app/v1/boards");
    }

    @Cuando("consulta un tablero que no existe")
    public void consulta_un_tablero_inexistente() {
        api.get("/api/app/v1/boards/" + UUID.randomUUID());
    }

    @Cuando("{string} consulta el tablero de otra persona")
    public void consulta_el_tablero_ajeno(String quien) {
        api.get("/api/app/v1/boards/" + api.tablero());
    }

    @Cuando("{string} intenta eliminar el tablero de otra persona")
    public void intenta_eliminar_el_tablero_ajeno(String quien) {
        api.delete("/api/app/v1/boards/" + api.tablero());
    }
}

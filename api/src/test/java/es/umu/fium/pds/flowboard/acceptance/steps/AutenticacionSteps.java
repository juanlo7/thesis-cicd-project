package es.umu.fium.pds.flowboard.acceptance.steps;

import es.umu.fium.pds.flowboard.acceptance.apoyo.BuzonDePruebas;
import es.umu.fium.pds.flowboard.acceptance.apoyo.ClienteApi;
import es.umu.fium.pds.flowboard.adapters.rest.dto.request.auth.RegisterRequest;
import es.umu.fium.pds.flowboard.adapters.rest.dto.request.auth.ValidateRequest;
import io.cucumber.java.es.Dado;
import io.cucumber.java.es.Y;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Pasos de alta de usuario.
 *
 * Completan el ciclo real de registro: alta, lectura del codigo en el buzon y validacion. No hay
 * atajos --ni tokens fabricados a mano, ni usuarios insertados en la base de datos-- porque ese
 * ciclo es en si mismo una de las cosas que hay que verificar, y porque un escenario que se salta
 * la autenticacion deja sin ejercitar el filtro JWT y la cadena de seguridad.
 */
public class AutenticacionSteps {

    private final ClienteApi api;
    private final BuzonDePruebas buzon;

    /** Correo de cada persona nombrada en el escenario, para poder darle la vuelta al token. */
    private final Map<String, String> correos = new HashMap<>();
    private final Map<String, String> tokens = new HashMap<>();

    @Autowired
    AutenticacionSteps(ClienteApi api, BuzonDePruebas buzon) {
        this.api = api;
        this.buzon = buzon;
    }

    @Dado("un usuario registrado llamado {string}")
    public void un_usuario_registrado(String nombre) {
        registrar(nombre);
        api.usarToken(tokens.get(nombre));
    }

    @Y("otro usuario registrado llamado {string}")
    public void otro_usuario_registrado(String nombre) {
        String tokenActual = api.token();
        registrar(nombre);
        api.usarToken(tokenActual);
    }

    @Y("{string} inicia sesion")
    public void inicia_sesion(String nombre) {
        api.usarToken(tokens.get(nombre));
    }

    /** Alta completa: registro, codigo leido del buzon y validacion que devuelve los tokens. */
    private void registrar(String nombre) {
        String correo = ClienteApi.correoUnico();
        correos.put(nombre, correo);

        api.post("/api/auth/register", new RegisterRequest(nombre, correo, "Secreta123"));
        assertEquals(201, api.estado(),
                "El registro de " + nombre + " deberia responder 201, y respondio: " + api.cuerpoEnCrudo());

        String codigo = buzon.esperarCodigoPara(correo);

        api.post("/api/auth/validate", new ValidateRequest(codigo, correo));
        assertEquals(200, api.estado(), "La validacion de " + nombre + " deberia responder 200");

        tokens.put(nombre, api.cuerpo().get("access_token").asText());
    }

    public String correoDe(String nombre) {
        return correos.get(nombre);
    }

    public String tokenDe(String nombre) {
        return tokens.get(nombre);
    }
}

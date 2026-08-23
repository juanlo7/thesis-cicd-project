package es.umu.fium.pds.flowboard.acceptance.apoyo;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.test.web.reactive.server.EntityExchangeResult;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.time.Duration;
import java.util.UUID;

/**
 * Cliente HTTP compartido por todos los pasos, y estado del escenario en curso.
 *
 * Es el "world" de Cucumber: cada escenario recibe una instancia nueva --el ambito de los pasos es
 * el escenario-- de modo que el token, la ultima respuesta y el tablero en juego no se filtran de
 * un escenario a otro.
 *
 * Los escenarios atacan la aplicacion por la red, sobre el puerto real en el que se ha levantado, y
 * no conocen ninguna clase de dentro salvo los DTO del contrato. Esa es la diferencia con la
 * version anterior, que entraba por el puerto de entrada del dominio y por tanto se saltaba el
 * filtro JWT, la cadena de seguridad, el controlador y el mapeo.
 */
@Component
public class ClienteApi {

    private static final Duration ESPERA = Duration.ofSeconds(20);

    private final Environment entorno;

    private WebTestClient cliente;
    private String token;
    private WebTestClient.ResponseSpec ultimaRespuesta;
    private JsonNode ultimoCuerpo;
    private String ultimoCuerpoCrudo;
    private String tableroId;

    ClienteApi(Environment entorno) {
        this.entorno = entorno;
    }

    /**
     * El puerto se resuelve la primera vez que se usa, no al construir el bean.
     *
     * {@code local.server.port} lo publica Spring Boot <em>despues</em> de levantar el servidor, de
     * modo que leerlo en el constructor --o con {@code @Value} sobre un campo-- rompe el arranque
     * del contexto con un PlaceholderResolutionException.
     */
    private WebTestClient cliente() {
        if (cliente == null) {
            cliente = WebTestClient.bindToServer()
                    .baseUrl("http://localhost:" + entorno.getRequiredProperty("local.server.port"))
                    .responseTimeout(ESPERA)
                    .build();
        }
        return cliente;
    }

    // ------------------------------------------------------------------ peticiones

    public void get(String ruta) {
        WebTestClient.RequestHeadersSpec<?> peticion = cliente().get().uri(ruta);
        autenticar(peticion);
        ultimaRespuesta = peticion.exchange();
        recogerCuerpo();
    }

    public void post(String ruta, Object cuerpo) {
        WebTestClient.RequestBodySpec peticion = cliente().post().uri(ruta);
        ultimaRespuesta = enviar(peticion, cuerpo);
        recogerCuerpo();
    }

    public void put(String ruta, Object cuerpo) {
        WebTestClient.RequestBodySpec peticion = cliente().put().uri(ruta);
        ultimaRespuesta = enviar(peticion, cuerpo);
        recogerCuerpo();
    }

    public void delete(String ruta) {
        WebTestClient.RequestHeadersSpec<?> peticion = cliente().delete().uri(ruta);
        autenticar(peticion);
        ultimaRespuesta = peticion.exchange();
        recogerCuerpo();
    }

    private WebTestClient.ResponseSpec enviar(WebTestClient.RequestBodySpec peticion, Object cuerpo) {
        autenticar(peticion);
        peticion.contentType(MediaType.APPLICATION_JSON);
        return cuerpo == null ? peticion.exchange() : peticion.bodyValue(cuerpo).exchange();
    }

    /** Pone la cabecera Authorization si el escenario ha iniciado sesion. */
    private void autenticar(WebTestClient.RequestHeadersSpec<?> peticion) {
        peticion.accept(MediaType.APPLICATION_JSON);
        if (token != null) {
            peticion.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        }
    }

    private void recogerCuerpo() {
        EntityExchangeResult<byte[]> resultado = ultimaRespuesta.expectBody().returnResult();
        byte[] bytes = resultado.getResponseBody();
        ultimoCuerpo = null;
        ultimoCuerpoCrudo = bytes == null ? null : new String(bytes, java.nio.charset.StandardCharsets.UTF_8);
        if (bytes != null && bytes.length > 0) {
            try {
                ultimoCuerpo = new com.fasterxml.jackson.databind.ObjectMapper().readTree(bytes);
            } catch (Exception ignorado) {
                // Hay respuestas que no son JSON (el registro devuelve texto plano). No es un fallo.
            }
        }
    }

    // ------------------------------------------------------------------ lectura del resultado

    public int estado() {
        return ultimaRespuesta.returnResult(Void.class).getStatus().value();
    }

    /** El cuerpo en crudo, para que un fallo inesperado se explique solo en el mensaje. */
    public String cuerpoEnCrudo() {
        return ultimoCuerpoCrudo == null ? "(sin cuerpo)" : ultimoCuerpoCrudo;
    }

    public JsonNode cuerpo() {
        if (ultimoCuerpo == null) {
            throw new IllegalStateException("La ultima respuesta no traia un cuerpo JSON");
        }
        return ultimoCuerpo;
    }

    // ------------------------------------------------------------------ estado del escenario

    public void usarToken(String token) {
        this.token = token;
    }

    public void sinToken() {
        this.token = null;
    }

    public String token() {
        return token;
    }

    public void recordarTablero(String id) {
        this.tableroId = id;
    }

    public String tablero() {
        if (tableroId == null) {
            throw new IllegalStateException("Ningun escenario ha creado todavia un tablero");
        }
        return tableroId;
    }

    /**
     * Direccion distinta en cada escenario.
     *
     * El entorno de prueba conserva su base de datos entre escenarios, asi que una direccion fija
     * haria fallar el segundo con "este email ya esta en uso" y el fallo pareceria de la prueba
     * cuando seria un residuo del anterior. Aislar por identidad, y no vaciando la base, es lo que
     * permite ademas que los escenarios no se pisen entre si.
     */
    public static String correoUnico() {
        return "escenario-" + UUID.randomUUID() + "@flowboard.test";
    }
}

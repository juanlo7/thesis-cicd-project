package es.umu.fium.pds.flowboard.application.usecases.auth;

import es.umu.fium.pds.flowboard.domain.model.user.User;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.security.SignatureException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas de la firma y la validacion real de los tokens.
 *
 * Esta clase no tenia ninguna prueba, y no por casualidad: recibia su configuracion con
 * {@code @Value} sobre campos, de modo que solo podia existir dentro de un contenedor de Spring.
 * En todas las demas pruebas se mockeaba, con lo que <strong>la firma, la caducidad y la validacion
 * reales no se ejercitaban en ningun sitio</strong>: se daba por hecho que funcionaban.
 *
 * Pasada la configuracion al constructor, se instancia con tres valores y se puede comprobar lo que
 * de verdad importa de un mecanismo de autenticacion: que un token ajeno no cuela, que uno caducado
 * no cuela, y que uno manipulado tampoco.
 */
@DisplayName("Emision y validacion de tokens")
class JwtServiceImplTest {

    /** Clave de mentira, solo para las pruebas. Cualquier cadena base64 de longitud suficiente. */
    private static final String CLAVE =
            "Y2xhdmUtZGUtdGVzdC1oczM4NC1zb2xvLXBhcmEtcHJ1ZWJhcy0xMjM0NTY3ODkwYWJjZGVm";
    private static final String OTRA_CLAVE =
            "b3RyYS1jbGF2ZS1kaXN0aW50YS1kZS10ZXN0LWNvbi1sYS1taXNtYS1sb25naXR1ZC0xMjM=";

    private static final long UN_DIA = 86_400_000L;
    private static final long SIETE_DIAS = 604_800_000L;

    private JwtServiceImpl jwtService;
    private User ana;

    @BeforeEach
    void setUp() {
        jwtService = new JwtServiceImpl(CLAVE, UN_DIA, SIETE_DIAS);
        ana = new User("Ana", "ana@flowboard.test", "hash", true);
    }

    @Nested
    @DisplayName("Al emitir un token")
    class AlEmitir {

        @Test
        void el_token_de_acceso_deberia_llevar_el_correo_como_sujeto() {
            String token = jwtService.generateAccessToken(ana);

            assertEquals("ana@flowboard.test", jwtService.extractEmail(token));
        }

        @Test
        void el_token_de_refresco_deberia_llevar_tambien_el_correo() {
            String token = jwtService.generateRefreshToken(ana);

            assertEquals("ana@flowboard.test", jwtService.extractEmail(token));
        }

        /** Caducidades distintas: si fueran iguales, el refresco no serviría de nada. */
        @Test
        void el_token_de_acceso_y_el_de_refresco_deberian_ser_distintos() {
            assertNotEquals(
                    jwtService.generateAccessToken(ana),
                    jwtService.generateRefreshToken(ana));
        }

        @Test
        void un_token_recien_emitido_deberia_ser_valido_para_su_usuario() {
            String token = jwtService.generateAccessToken(ana);

            assertTrue(jwtService.isValidToken(token, ana));
        }
    }

    @Nested
    @DisplayName("Al validar un token que no deberia valer")
    class AlValidar {

        /**
         * El caso que de verdad importa: el token esta bien firmado y no ha caducado, pero pertenece
         * a otra persona. Si esto pasara, cualquiera podria operar como cualquiera.
         */
        @Test
        void el_token_de_una_persona_no_deberia_valer_para_otra() {
            User bruno = new User("Bruno", "bruno@flowboard.test", "hash", true);
            String tokenDeAna = jwtService.generateAccessToken(ana);

            assertFalse(jwtService.isValidToken(tokenDeAna, bruno));
        }

        /** Firmado con otra clave: es el ataque evidente contra un servidor que no verifique. */
        @Test
        void lanza_excepcion_si_el_token_esta_firmado_con_otra_clave() {
            JwtServiceImpl impostor = new JwtServiceImpl(OTRA_CLAVE, UN_DIA, SIETE_DIAS);
            String tokenAjeno = impostor.generateAccessToken(ana);

            assertThrows(SignatureException.class,
                    () -> jwtService.isValidToken(tokenAjeno, ana));
        }

        @Test
        void lanza_excepcion_si_el_token_esta_manipulado() {
            String token = jwtService.generateAccessToken(ana);
            String manipulado = token.substring(0, token.length() - 4) + "AAAA";

            assertThrows(Exception.class, () -> jwtService.extractEmail(manipulado));
        }

        @Test
        void lanza_excepcion_si_el_token_no_tiene_forma_de_token() {
            assertThrows(MalformedJwtException.class,
                    () -> jwtService.extractEmail("esto.no.es.un.token"));
        }

        /**
         * Caducidad negativa: el token nace ya vencido. Es la unica forma de comprobar el rechazo
         * por caducidad sin esperar de verdad, y sin acoplar la prueba a un reloj simulado.
         */
        @Test
        void lanza_excepcion_si_el_token_ha_caducado() {
            JwtServiceImpl caducador = new JwtServiceImpl(CLAVE, -1000L, -1000L);
            String vencido = caducador.generateAccessToken(ana);

            assertThrows(ExpiredJwtException.class, () -> jwtService.isValidToken(vencido, ana));
        }
    }

    @Nested
    @DisplayName("La configuracion entra por el constructor")
    class LaConfiguracion {

        /**
         * Que esta prueba pueda existir es el resultado del cambio: antes la clase no era
         * instanciable fuera de un contenedor de Spring.
         */
        @Test
        void dos_servicios_con_claves_distintas_no_se_reconocen_los_tokens() {
            JwtServiceImpl uno = new JwtServiceImpl(CLAVE, UN_DIA, SIETE_DIAS);
            JwtServiceImpl otro = new JwtServiceImpl(OTRA_CLAVE, UN_DIA, SIETE_DIAS);
            String token = uno.generateAccessToken(ana);

            assertAll(
                    () -> assertTrue(uno.isValidToken(token, ana)),
                    () -> assertThrows(SignatureException.class, () -> otro.isValidToken(token, ana)));
        }
    }
}

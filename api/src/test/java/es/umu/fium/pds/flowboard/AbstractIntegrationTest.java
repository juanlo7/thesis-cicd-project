package es.umu.fium.pds.flowboard;

import com.icegreen.greenmail.util.GreenMail;
import com.icegreen.greenmail.util.ServerSetup;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Base de las pruebas que necesitan la aplicacion en marcha con su base de datos.
 *
 * <p>Levanta un PostgreSQL real y efimero, de modo que las pruebas se ejercitan contra el mismo
 * motor que produccion y las migraciones de Flyway se aplican en cada ejecucion: si divergen del
 * modelo de entidades, el arranque con {@code ddl-auto: validate} hace fallar la construccion.
 *
 * <p>El contenedor se arranca una sola vez por JVM desde el bloque estatico y no con
 * {@code @Testcontainers}, que lo levantaria y pararia una vez por clase.
 */
@SpringBootTest
@ActiveProfiles("test")
public abstract class AbstractIntegrationTest {

    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");

    /**
     * Buzon SMTP en proceso, en un puerto libre elegido por el sistema. El registro manda un codigo
     * por correo, asi que sin buzon las pruebas que completan un alta no pasan de ahi.
     *
     * <p>El puerto no puede ser fijo: el agente tiene dos ejecutores, y dos builds simultaneos en
     * JVM distintas intentaban abrir el mismo y el segundo fallaba con {@code Address already in
     * use}.
     */
    private static final int PUERTO_SMTP = puertoLibre();

    public static final GreenMail BUZON =
            new GreenMail(new ServerSetup(PUERTO_SMTP, "localhost", ServerSetup.PROTOCOL_SMTP));

    static {
        POSTGRES.start();
        BUZON.start();
        Runtime.getRuntime().addShutdownHook(new Thread(BUZON::stop));
    }

    /** Pide al sistema un puerto libre y lo suelta para que lo tome GreenMail. */
    private static int puertoLibre() {
        try (java.net.ServerSocket socket = new java.net.ServerSocket(0)) {
            return socket.getLocalPort();
        } catch (java.io.IOException e) {
            throw new IllegalStateException("No se pudo reservar un puerto para el buzon", e);
        }
    }

    /**
     * Publica a la aplicacion el puerto asignado al buzon. Declararlo en
     * {@code application-test.yml} exigiria conocerlo de antemano.
     */
    @DynamicPropertySource
    static void configurarCorreo(DynamicPropertyRegistry registro) {
        registro.add("spring.mail.port", () -> PUERTO_SMTP);
    }
}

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
 * <p>Levanta un PostgreSQL real y efimero en lugar de una base de datos embebida. Esto tiene dos
 * consecuencias buenas: las pruebas de integracion se ejercitan contra el mismo motor que
 * produccion, y <strong>las migraciones de Flyway se aplican en cada ejecucion</strong>, con lo que
 * cualquier divergencia entre las migraciones y el modelo de entidades hace fallar la construccion
 * (la aplicacion arranca con {@code ddl-auto: validate}).
 *
 * <p>La clase se importa de {@code org.testcontainers.postgresql}, no de
 * {@code org.testcontainers.containers}: Testcontainers 2.0 movio cada contenedor a su propio
 * paquete y dejo la ubicacion antigua marcada como obsoleta. La nueva ademas ya no es generica.
 *
 * <p>El contenedor se arranca una sola vez por JVM desde el bloque estatico, en lugar de usar
 * {@code @Testcontainers}, que lo arrancaria y pararia una vez por clase de prueba. Ryuk, el
 * contenedor auxiliar de Testcontainers, se encarga de retirarlo al terminar.
 */
@SpringBootTest
@ActiveProfiles("test")
public abstract class AbstractIntegrationTest {

    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");

    /**
     * Buzon SMTP en proceso, en un <strong>puerto libre elegido por el sistema</strong>.
     *
     * El registro de FlowBoard manda un codigo por correo, asi que sin un buzon al que hablar las
     * pruebas que completan un alta no pasan de ahi.
     *
     * <p>El puerto no puede ser fijo, y esto costo un build en rojo: el agente de integracion tiene
     * <strong>dos ejecutores</strong>, de modo que dos ramas se construyen a la vez, cada una en su
     * JVM, y ambas intentaban abrir el 3025. La segunda fallaba con {@code Address already in use}.
     * Un servidor por JVM no basta cuando hay varias JVM en la misma maquina: <strong>el puerto es
     * un recurso del sistema operativo</strong>. Con el puerto 0 lo asigna el, y no hay nada que
     * disputarse.
     */
    private static final int PUERTO_SMTP = puertoLibre();

    public static final GreenMail BUZON =
            new GreenMail(new ServerSetup(PUERTO_SMTP, "localhost", ServerSetup.PROTOCOL_SMTP));

    static {
        POSTGRES.start();
        BUZON.start();
        Runtime.getRuntime().addShutdownHook(new Thread(BUZON::stop));
    }

    /**
     * Pide al sistema un puerto libre y lo suelta.
     *
     * Entre soltarlo y que GreenMail lo tome hay una ventana teorica en la que otro proceso podria
     * cogerlo, pero es la forma habitual de resolver esto y no depende de que la biblioteca informe
     * correctamente del puerto que acabo asignandose.
     */
    private static int puertoLibre() {
        try (java.net.ServerSocket socket = new java.net.ServerSocket(0)) {
            return socket.getLocalPort();
        } catch (java.io.IOException e) {
            throw new IllegalStateException("No se pudo reservar un puerto para el buzon", e);
        }
    }

    /**
     * Publica a la aplicacion el puerto que el sistema acabo de asignar al buzon.
     *
     * Se resuelve al construir el contexto, cuando el servidor ya esta arrancado y su puerto real se
     * conoce; declararlo en {@code application-test.yml} exigiria saberlo de antemano.
     */
    @DynamicPropertySource
    static void configurarCorreo(DynamicPropertyRegistry registro) {
        registro.add("spring.mail.port", () -> PUERTO_SMTP);
    }
}

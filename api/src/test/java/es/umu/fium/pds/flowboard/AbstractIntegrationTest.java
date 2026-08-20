package es.umu.fium.pds.flowboard;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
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

    static {
        POSTGRES.start();
    }
}

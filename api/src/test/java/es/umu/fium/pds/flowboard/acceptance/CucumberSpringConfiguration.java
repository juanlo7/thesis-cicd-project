package es.umu.fium.pds.flowboard.acceptance;

import es.umu.fium.pds.flowboard.AbstractIntegrationTest;
import io.cucumber.spring.CucumberContextConfiguration;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Enlaza Cucumber con el contexto de Spring.
 *
 * <p>Hereda de {@link AbstractIntegrationTest}, asi que los escenarios se ejecutan contra el mismo
 * PostgreSQL efimero que el resto de pruebas de integracion, con las migraciones de Flyway
 * aplicadas.
 *
 * <p>La diferencia con la version anterior esta en {@code webEnvironment}: el contexto arranca
 * ahora con un <strong>servidor real en un puerto libre</strong>, porque los escenarios entran por
 * la API REST y no por el puerto de entrada del dominio. Eso hace que cada escenario atraviese la
 * cadena completa --filtro JWT, reglas de autorizacion, controlador, mapeadores, JPA y base de
 * datos-- en lugar de saltarse el adaptador, que es donde §2.4 situa el valor de estas pruebas.
 */
@CucumberContextConfiguration
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class CucumberSpringConfiguration extends AbstractIntegrationTest {
}

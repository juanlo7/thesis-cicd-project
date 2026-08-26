package es.umu.fium.pds.flowboard.acceptance;

import es.umu.fium.pds.flowboard.AbstractIntegrationTest;
import io.cucumber.spring.CucumberContextConfiguration;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Enlaza Cucumber con el contexto de Spring.
 *
 * <p>Hereda de {@link AbstractIntegrationTest}, asi que los escenarios se ejecutan contra el mismo
 * PostgreSQL efimero que el resto de pruebas de integracion. El contexto arranca con un servidor
 * real en un puerto libre porque los escenarios entran por la API REST, de modo que cada uno
 * atraviesa la cadena completa: filtro JWT, autorizacion, controlador, mapeadores, JPA y base de
 * datos.
 */
@CucumberContextConfiguration
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class CucumberSpringConfiguration extends AbstractIntegrationTest {
}

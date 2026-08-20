package es.umu.fium.pds.flowboard.acceptance;

import es.umu.fium.pds.flowboard.AbstractIntegrationTest;
import io.cucumber.spring.CucumberContextConfiguration;

/**
 * Enlaza Cucumber con el contexto de Spring.
 *
 * <p>Hereda de {@link AbstractIntegrationTest}, asi que los escenarios se ejecutan contra el mismo
 * PostgreSQL efimero y el mismo contexto cacheado que el resto de pruebas de integracion.
 */
@CucumberContextConfiguration
public class CucumberSpringConfiguration extends AbstractIntegrationTest {
}

package es.umu.fium.pds.flowboard.acceptance;

import org.junit.platform.suite.api.ConfigurationParameter;
import org.junit.platform.suite.api.IncludeEngines;
import org.junit.platform.suite.api.SelectClasspathResource;
import org.junit.platform.suite.api.Suite;

import static io.cucumber.junit.platform.engine.Constants.GLUE_PROPERTY_NAME;
import static io.cucumber.junit.platform.engine.Constants.PLUGIN_PROPERTY_NAME;

/**
 * Lanza los escenarios de comportamiento.
 *
 * <p>El nombre acaba en {@code IntegrationTest} a proposito: es lo que hace que los recoja Failsafe
 * y no Surefire, de modo que corren en la etapa de integracion y no en la de pruebas rapidas.
 *
 * <p>El informe HTML deja los escenarios legibles para alguien que no lea Java, que es la mitad del
 * argumento de escribirlos en Gherkin. El pipeline lo archiva como artefacto del build.
 */
@Suite
@IncludeEngines("cucumber")
@SelectClasspathResource("features")
@ConfigurationParameter(key = GLUE_PROPERTY_NAME, value = "es.umu.fium.pds.flowboard.acceptance")
@ConfigurationParameter(
        key = PLUGIN_PROPERTY_NAME,
        value = "pretty, html:target/cucumber-reports/report.html")
public class CucumberIntegrationTest {
}

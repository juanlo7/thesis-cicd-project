package es.umu.fium.pds.flowboard.acceptance.steps;

import es.umu.fium.pds.flowboard.acceptance.apoyo.BuzonDePruebas;
import io.cucumber.java.After;
import io.cucumber.java.Before;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Vacia el buzon entre escenarios.
 *
 * El servidor lo arranca y lo para el propio contexto de Spring; aqui solo se limpia, para que
 * cada escenario lea el correo que el mismo provoco. Levantarlo y pararlo en cada escenario
 * costaria un puerto en TIME_WAIT y pondria las pruebas a merced del sistema operativo.
 */
public class GanchosDelEscenario {

    private final BuzonDePruebas buzon;

    @Autowired
    GanchosDelEscenario(BuzonDePruebas buzon) {
        this.buzon = buzon;
    }

    @Before
    public void antesDeCadaEscenario() {
        buzon.vaciar();
    }

    @After
    public void despuesDeCadaEscenario() {
        buzon.vaciar();
    }
}

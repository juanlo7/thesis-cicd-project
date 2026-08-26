package es.umu.fium.pds.flowboard.acceptance.apoyo;

import com.icegreen.greenmail.util.GreenMail;
import com.icegreen.greenmail.util.GreenMailUtil;
import jakarta.mail.internet.MimeMessage;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Servidor SMTP en proceso para los escenarios de comportamiento.
 *
 * <p>El registro es en dos pasos y sin el codigo que llega por correo no hay sesion, asi que los
 * escenarios, que entran por la API REST, no pasarian de la pantalla de acceso. Se lee del correo
 * realmente enviado y no de la base de datos, para que el escenario no sepa como esta implementada
 * la aplicacion. Es el equivalente en proceso del buzon de preproduccion.
 */
@Component
public class BuzonDePruebas {

    private static final Pattern CODIGO = Pattern.compile("es:\\s*([A-Za-z0-9]+)");

    /**
     * Lo arranca {@link es.umu.fium.pds.flowboard.AbstractIntegrationTest}, una sola vez por JVM.
     */
    private static final GreenMail SERVIDOR = es.umu.fium.pds.flowboard.AbstractIntegrationTest.BUZON;

    /** Vacia el buzon entre escenarios para que cada uno lea el correo que el mismo provoco. */
    public void vaciar() {
        SERVIDOR.reset();
    }

    /**
     * Espera al mensaje dirigido a esa direccion y devuelve el codigo que contiene.
     *
     * Se sondea en lugar de dormir un tiempo fijo: el envio ocurre despues de que la peticion de
     * registro haya respondido, asi que no hay ningun instante garantizado en el que este listo, y
     * un tiempo fijo daria una prueba que pasa en una maquina y falla en otra.
     */
    public String esperarCodigoPara(String direccion) {
        for (int intento = 0; intento < 25; intento++) {
            MimeMessage mensaje = buscar(direccion);
            if (mensaje != null) {
                return extraerCodigo(GreenMailUtil.getBody(mensaje));
            }
            // Espera a que llegue al menos un mensaje mas de los que ya hay. Es la primitiva de
            // sincronizacion del propio servidor: devuelve en cuanto entra el correo, y agota el
            // plazo si no entra ninguno, en lugar de dormir un tiempo fijo a ciegas.
            SERVIDOR.waitForIncomingEmail(200, SERVIDOR.getReceivedMessages().length + 1);
        }
        throw new IllegalStateException("No llego ningun correo para " + direccion);
    }

    private MimeMessage buscar(String direccion) {
        return Arrays.stream(SERVIDOR.getReceivedMessages())
                .filter(mensaje -> destinatarios(mensaje).toLowerCase().contains(direccion.toLowerCase()))
                .findFirst()
                .orElse(null);
    }

    private String destinatarios(MimeMessage mensaje) {
        try {
            return Arrays.toString(mensaje.getAllRecipients());
        } catch (Exception _) {
            return "";
        }
    }

    private String extraerCodigo(String cuerpo) {
        Matcher encontrado = CODIGO.matcher(cuerpo);
        if (!encontrado.find()) {
            throw new IllegalStateException("El correo no contiene ningun codigo reconocible:\n" + cuerpo);
        }
        return encontrado.group(1);
    }

}

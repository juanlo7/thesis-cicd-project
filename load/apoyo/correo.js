import http from 'k6/http';

/**
 * Lectura del buzon de pruebas de preproduccion, desde k6.
 *
 * Equivale al ayudante de las pruebas de sistema (e2e/tests/apoyo/correo.ts) y existe por el
 * mismo motivo: el registro de FlowBoard manda un codigo por correo y sin ese codigo no hay
 * sesion. Como el escenario de carga tiene que ejercitar endpoints autenticados --que son los
 * que tocan la base de datos--, necesita darse de alta primero.
 *
 * Se lee por HTTP, igual que se lee la aplicacion, de modo que k6 sigue siendo un cliente de red
 * puro: no sabe como esta desplegado el entorno ni tiene acceso a su base de datos.
 */
const MAILPIT_URL = __ENV.MAILPIT_URL || 'http://localhost:8025';

/**
 * Espera al mensaje dirigido a `direccion` y devuelve su cuerpo en texto plano.
 *
 * Se sondea en lugar de dormir un tiempo fijo: el envio ocurre despues de que la peticion de
 * registro haya respondido, asi que no hay ningun instante garantizado en el que este listo.
 *
 * Nota sobre el bucle de espera: aqui no se usa `sleep()` de k6 porque esto corre en `setup()`,
 * fuera del ciclo de las unidades virtuales, y lo que interesa es que el arranque no se alargue
 * mas de la cuenta. Un sondeo corto y acotado es suficiente.
 */
export function esperarCodigoDeAcceso(direccion, intentos = 30) {
  for (let i = 0; i < intentos; i++) {
    const listado = http.get(`${MAILPIT_URL}/api/v1/messages?limit=50`);
    if (listado.status === 200) {
      const mensajes = listado.json('messages') || [];
      const mensaje = mensajes.find((m) =>
        (m.To || []).some((d) => d.Address.toLowerCase() === direccion.toLowerCase()),
      );
      if (mensaje) {
        const detalle = http.get(`${MAILPIT_URL}/api/v1/message/${mensaje.ID}`);
        if (detalle.status === 200) {
          return extraerCodigo(detalle.json('Text'));
        }
      }
    }
    // Espera activa breve: `sleep` de k6 solo tiene sentido dentro de las unidades virtuales.
    const hasta = Date.now() + 500;
    while (Date.now() < hasta) {
      // esperando
    }
  }
  throw new Error(`No llego ningun correo para ${direccion}`);
}

/**
 * Extrae el codigo del cuerpo del correo.
 *
 * El texto lo compone MailSenderImpl: "Tu codigo de acceso temporal es: XYZ".
 */
export function extraerCodigo(cuerpo) {
  const encontrado = /es:\s*([A-Za-z0-9]+)/.exec(cuerpo);
  if (!encontrado) {
    throw new Error(`El correo no contiene ningun codigo reconocible:\n${cuerpo}`);
  }
  return encontrado[1];
}

/** Direccion distinta en cada ejecucion, por el mismo motivo que en las pruebas de sistema. */
export function direccionUnica() {
  return `k6-${Date.now()}-${Math.floor(Math.random() * 1e6)}@flowboard.test`;
}

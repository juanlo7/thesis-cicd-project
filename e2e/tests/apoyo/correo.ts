import { APIRequestContext, expect, request } from '@playwright/test';

/**
 * Lectura del buzon de pruebas de preproduccion.
 *
 * El registro de FlowBoard es en dos pasos: la aplicacion manda un codigo por correo y sin ese
 * codigo no hay sesion. El entorno lleva un contenedor de Mailpit que recoge todo lo que la
 * aplicacion envia y lo expone por HTTP, de modo que estas pruebas obtienen el codigo **por la
 * red**, igual que obtienen cualquier otra cosa. Siguen siendo un cliente de red puro: no saben
 * como esta desplegado el entorno ni tienen acceso a su base de datos.
 *
 * La direccion del buzon se pasa en MAILPIT_URL; por defecto, la publicada en el anfitrion.
 */
const MAILPIT_URL = process.env.MAILPIT_URL ?? 'http://localhost:8025';

/** Contexto propio: el buzon no es la aplicacion y no comparte su `baseURL` ni sus cookies. */
async function contextoDelBuzon(): Promise<APIRequestContext> {
  return request.newContext({ baseURL: MAILPIT_URL });
}

/*
 * No se vacia el buzon entre pruebas, y es deliberado.
 *
 * La primera version lo hacia, para que el mensaje leido solo pudiera ser el recien enviado. Es
 * un error: el buzon es un recurso COMPARTIDO por todas las pruebas, de modo que dos que corran
 * en paralelo se borrarian el correo la una a la otra. El fallo seria intermitente y dependeria
 * del numero de trabajadores, que es la peor clase de prueba fragil.
 *
 * Lo que aisla una prueba de otra es que cada una registra una direccion distinta, y la busqueda
 * de abajo filtra por destinatario. Aislar por identidad en lugar de por limpieza es lo que
 * permite ejecutarlas en paralelo sin coordinarlas.
 */

/**
 * Espera al mensaje dirigido a `direccion` y devuelve su cuerpo en texto plano.
 *
 * Se sondea en lugar de esperar un tiempo fijo: el envio del correo ocurre despues de que la
 * peticion de registro haya respondido, asi que no hay ningun momento garantizado en el que
 * este ya disponible. Un `waitForTimeout` daria una prueba que pasa en una maquina y falla en
 * otra.
 */
export async function esperarMensaje(direccion: string, tiempoMaximoMs = 15_000): Promise<string> {
  const buzon = await contextoDelBuzon();
  const limite = Date.now() + tiempoMaximoMs;

  try {
    while (Date.now() < limite) {
      const listado = await buzon.get('/api/v1/messages', { params: { limit: 50 } });
      if (listado.ok()) {
        const { messages } = (await listado.json()) as {
          messages: Array<{ ID: string; To: Array<{ Address: string }> }>;
        };
        const mensaje = messages.find((m) =>
          m.To.some((destinatario) => destinatario.Address.toLowerCase() === direccion.toLowerCase()),
        );
        if (mensaje) {
          const detalle = await buzon.get(`/api/v1/message/${mensaje.ID}`);
          expect(detalle.ok(), 'el buzon listo el mensaje pero no pudo devolverlo').toBeTruthy();
          const { Text } = (await detalle.json()) as { Text: string };
          return Text;
        }
      }
      await new Promise((seguir) => setTimeout(seguir, 500));
    }
    throw new Error(`No llego ningun correo para ${direccion} en ${tiempoMaximoMs} ms`);
  } finally {
    await buzon.dispose();
  }
}

/**
 * Extrae el codigo de acceso del cuerpo del correo.
 *
 * El texto lo compone MailSenderImpl y dice: "Tu codigo de acceso temporal es: XYZ". El codigo
 * son tres caracteres del alfabeto que genera AuthServiceImpl.
 */
export function extraerCodigo(cuerpo: string): string {
  const encontrado = /es:\s*([A-Za-z0-9]+)/.exec(cuerpo);
  if (!encontrado) {
    throw new Error(`El correo no contiene ningun codigo reconocible:\n${cuerpo}`);
  }
  return encontrado[1];
}

/** Atajo para el caso habitual: esperar el correo de una direccion y quedarse con su codigo. */
export async function esperarCodigoDeAcceso(direccion: string): Promise<string> {
  return extraerCodigo(await esperarMensaje(direccion));
}

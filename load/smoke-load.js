import http from 'k6/http';
import { check, sleep } from 'k6';
import { direccionUnica, esperarCodigoDeAcceso } from './apoyo/correo.js';

/**
 * Prueba de carga de referencia.
 *
 * Se ejecuta sobre el entorno de preproduccion, por las mismas razones que las pruebas de
 * sistema, y como verificacion PROGRAMADA mas que en cada integracion: su coste en tiempo y
 * recursos no lo justifica.
 *
 * QUE MIDE, Y POR QUE CAMBIO
 *
 * La primera version solo pedia /actuator/health y la pagina de inicio. Eso mide el servidor web,
 * no la aplicacion: ninguna de las dos peticiones consulta datos. El diseno justifica estas
 * pruebas con un caso muy concreto --"una consulta mal optimizada puede no alterar el
 * comportamiento funcional y multiplicar los tiempos de respuesta"--, y un escenario que no toca
 * la base de datos no puede detectar eso.
 *
 * Ahora el recorrido se autentica y ejercita los endpoints de tableros, que es donde el tiempo se
 * va en consultas. El health check se conserva porque es barato y sirve de referencia: si sube a
 * la vez que el resto, el problema es de la maquina y no de una consulta.
 *
 *   BASE_URL=http://localhost:8082 MAILPIT_URL=http://localhost:8025 k6 run load/smoke-load.js
 */

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8082';

export const options = {
  stages: [
    { duration: '30s', target: 10 },   // subida progresiva
    { duration: '1m', target: 10 },    // meseta
    { duration: '30s', target: 0 },    // bajada
  ],
  // Umbrales: si no se cumplen, k6 termina con codigo de error y el job falla.
  //
  // FIJADOS A PARTIR DE LA MEDICION, no inventados. La primera ejecucion del escenario
  // autenticado sobre preproduccion dio p(95) = 5,2 ms y 0% de error, con 2741 peticiones.
  //
  // El valor heredado era 500 ms, y con esa medicion no detectaba nada: haria falta empeorar
  // CIEN VECES para que saltara. Un umbral que solo se cruza en una catastrofe no sirve para lo
  // que §2.8 pide, que es detectar la degradacion que introduce un cambio concreto.
  //
  // Se deja en 50 ms: casi diez veces el valor medido, margen de sobra para el ruido de una
  // maquina que ademas sostiene el servidor de integracion, SonarQube, el registro y los tres
  // entornos, y aun asi lo bastante ajustado para que una consulta mal resuelta lo cruce.
  //
  // No es un objetivo de servicio. Es una referencia relativa a ESTE entorno, y volver a medirla
  // seria lo primero que habria que hacer al llevar esto a otra maquina.
  thresholds: {
    http_req_failed: ['rate<0.01'],           // menos del 1% de peticiones fallidas
    http_req_duration: ['p(95)<50'],          // el 95% por debajo de 50 ms
  },
};

/**
 * Se ejecuta UNA vez antes de la carga, y su valor de retorno llega a todas las unidades
 * virtuales. Aqui se da de alta un usuario y se prepara un tablero con contenido, de modo que lo
 * que se mide despues sean consultas sobre datos reales y no sobre un listado vacio.
 *
 * Lo que ocurre en `setup` no cuenta para los umbrales: k6 lo excluye de las metricas de la
 * prueba, asi que el coste del registro no contamina la medicion.
 */
export function setup() {
  const cabeceras = { headers: { 'Content-Type': 'application/json' } };
  const correo = direccionUnica();

  const registro = http.post(
    `${BASE_URL}/api/auth/register`,
    JSON.stringify({ userName: 'Carga', email: correo, password: 'Secreta123' }),
    cabeceras,
  );
  if (registro.status !== 201) {
    throw new Error(`El registro fallo con ${registro.status}: ${registro.body}`);
  }

  const codigo = esperarCodigoDeAcceso(correo);
  const validacion = http.post(
    `${BASE_URL}/api/auth/validate`,
    JSON.stringify({ email: correo, code: codigo }),
    cabeceras,
  );
  if (validacion.status !== 200) {
    throw new Error(`La validacion fallo con ${validacion.status}: ${validacion.body}`);
  }
  const token = validacion.json('access_token');

  const autenticado = {
    headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${token}` },
  };

  // Un tablero con algo dentro: medir el listado de un usuario sin tableros no diria nada sobre
  // el coste de las consultas.
  const tablero = http.post(
    `${BASE_URL}/api/app/v1/boards`,
    JSON.stringify({ name: 'Tablero de carga' }),
    autenticado,
  );
  if (tablero.status !== 200 && tablero.status !== 201) {
    throw new Error(`No se pudo crear el tablero: ${tablero.status} ${tablero.body}`);
  }

  return { token, boardId: tablero.json('id') };
}

export default function (datos) {
  const autenticado = {
    headers: { Authorization: `Bearer ${datos.token}` },
  };

  // Referencia barata: no consulta datos, asi que sirve para distinguir una maquina saturada de
  // una consulta que se ha degradado.
  const salud = http.get(`${BASE_URL}/actuator/health`);
  check(salud, {
    'el health check responde 200': (r) => r.status === 200,
    'el estado es UP': (r) => r.json('status') === 'UP',
  });

  // Listado de tableros del usuario: la consulta que todo el mundo ejecuta al entrar.
  const listado = http.get(`${BASE_URL}/api/app/v1/boards`, autenticado);
  check(listado, {
    'el listado de tableros responde 200': (r) => r.status === 200,
  });

  // Un tablero entero, con sus listas, tarjetas, etiquetas y miembros: es la peticion mas pesada
  // de la aplicacion, y por tanto la que primero acusa una consulta mal resuelta.
  const detalle = http.get(`${BASE_URL}/api/app/v1/boards/${datos.boardId}`, autenticado);
  check(detalle, {
    'el detalle del tablero responde 200': (r) => r.status === 200,
  });

  sleep(1);
}

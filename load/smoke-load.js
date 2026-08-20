import http from 'k6/http';
import { check, sleep } from 'k6';

/**
 * Prueba de carga de referencia.
 *
 * Se ejecuta sobre el entorno de preproduccion, por las mismas razones que las pruebas de
 * sistema, y como verificacion programada mas que en cada integracion: su coste en tiempo y
 * recursos no justifica ejecutarla continuamente.
 *
 * Su valor no esta solo en comprobar que el sistema aguanta un volumen dado, sino en detectar
 * degradaciones introducidas por un cambio concreto: una consulta mal optimizada puede no
 * alterar el comportamiento funcional y multiplicar los tiempos de respuesta.
 *
 *   BASE_URL=http://localhost:8080 k6 run load/smoke-load.js
 */

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080';

export const options = {
  stages: [
    { duration: '30s', target: 10 },   // subida progresiva
    { duration: '1m', target: 10 },    // meseta
    { duration: '30s', target: 0 },    // bajada
  ],
  // Umbrales: si no se cumplen, k6 termina con codigo de error y el pipeline falla.
  thresholds: {
    http_req_failed: ['rate<0.01'],           // menos del 1% de peticiones fallidas
    http_req_duration: ['p(95)<500'],         // el 95% por debajo de 500 ms
  },
};

export default function () {
  const health = http.get(`${BASE_URL}/actuator/health`);
  check(health, {
    'el health check responde 200': (r) => r.status === 200,
    'el estado es UP': (r) => r.json('status') === 'UP',
  });

  const spa = http.get(`${BASE_URL}/`);
  check(spa, {
    'la interfaz se sirve': (r) => r.status === 200,
  });

  sleep(1);
}

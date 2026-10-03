# Pruebas de carga (k6)

Se ejecutan sobre preproduccion y de forma programada, no en cada integracion: su coste no lo
justifica, y medir el rendimiento de un entorno que acaba de recrearse mediria sobre todo el ruido
del arranque.

```bash
ci/pruebas-de-carga.sh                 # como lo hace el pipeline: contenedor hermano
```

El script levanta la imagen oficial de k6, igual que las pruebas de sistema levantan la de
Playwright, para no tener que mantener a mano la version de un binario suelto en el agente.

Con un k6 instalado en la maquina:

```bash
BASE_URL=http://localhost:8082 MAILPIT_URL=http://localhost:8025 k6 run load/smoke-load.js
```

El escenario registra un usuario y crea un tablero en `setup()`, cuyo coste no cuenta para las
metricas, y luego cada unidad virtual pide el health check, el listado de tableros y el detalle de
uno. El health check se conserva como referencia barata: no consulta datos, asi que si sube a la
vez que el resto el problema es la maquina.

El umbral es `p(95) < 50 ms`. La medicion de referencia dio 5,2 ms con un 0 % de error sobre 2741
peticiones; el umbral heredado de 500 ms habria necesitado un empeoramiento de cien veces para
saltar. El job programado la confirma: el build `carga` #2 dio 5,4 ms sobre el mismo numero de
peticiones. Es una referencia relativa a esta maquina, no un objetivo de servicio.

Hay un solo escenario, el del recorrido de lectura mas frecuente. Los de escritura con
concurrencia se anadirian sobre esta base: el `setup()` ya deja preparado lo que necesitarian.

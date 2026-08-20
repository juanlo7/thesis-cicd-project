# Pruebas de carga (k6)

Se ejecutan sobre el entorno de preproduccion y de forma programada, no en cada integracion.

k6 es un binario suelto que hay que instalar aparte (no es una dependencia del proyecto):
<https://grafana.com/docs/k6/latest/set-up/install-k6/>.

```bash
BASE_URL=http://localhost:8080 k6 run load/smoke-load.js
```

Los escenarios se definen como codigo y se versionan junto al proyecto, en coherencia con el
principio de definir el proceso como codigo.

## Estado

Solo hay un escenario de referencia que ejercita el health check y el servido de la interfaz,
con umbrales sobre la tasa de error y el percentil 95 de latencia. Los escenarios sobre los
recorridos con carga real de la API (autenticacion, listado de tableros, creacion de tarjetas)
se anadiran sobre esta base.

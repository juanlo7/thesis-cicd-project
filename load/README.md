# Pruebas de carga (k6)

Se ejecutan sobre el entorno de **preproduccion** y de forma **programada**, no en cada
integracion: su coste no lo justifica, y una medicion de rendimiento sobre un entorno que acaba de
recrearse mediria sobre todo el ruido del arranque.

```bash
ci/pruebas-de-carga.sh                 # como lo hace el pipeline: contenedor hermano
```

El script levanta la imagen oficial de k6 como contenedor hermano, igual que las pruebas de sistema
levantan la de Playwright. k6 no es una dependencia del proyecto sino un binario suelto, y meterlo
en la imagen del agente significaria mantener su version a mano; con la imagen oficial, la version
queda fijada en la etiqueta como todo lo demas del montaje.

Si lo prefieres con un k6 instalado en tu maquina:

```bash
BASE_URL=http://localhost:8082 MAILPIT_URL=http://localhost:8025 k6 run load/smoke-load.js
```

## Que mide, y por que cambio

La primera version solo pedia `/actuator/health` y la pagina de inicio. Eso mide el servidor web,
no la aplicacion: **ninguna de las dos peticiones consulta datos**. El diseno justifica estas
pruebas con un caso muy concreto —«una consulta mal optimizada puede no alterar el comportamiento
funcional y multiplicar los tiempos de respuesta»— y un escenario que no toca la base de datos no
puede detectar eso.

Ahora el escenario:

1. En `setup()`, se **registra un usuario** —leyendo el codigo del buzon de pruebas por HTTP, igual
   que hacen las pruebas de sistema— y crea un tablero. Lo que ocurre en `setup` no cuenta para las
   metricas, asi que el coste del alta no contamina la medicion.
2. Cada unidad virtual pide el *health check*, **el listado de tableros** y **el detalle de uno**.

El *health check* se conserva a proposito: no consulta datos, asi que si sube a la vez que el resto
el problema es la maquina, y si sube solo el resto es una consulta.

## Los umbrales estan medidos, no inventados

La primera ejecucion del escenario autenticado dio **p(95) = 5,2 ms** y **0 % de error** sobre 2741
peticiones.

El umbral heredado era `p(95) < 500 ms`, y con esa medicion **no detectaba nada**: haria falta
empeorar cien veces para que saltara. Un umbral que solo se cruza en una catastrofe no sirve para lo
que se le pide. Se deja en **50 ms**: casi diez veces el valor medido —margen de sobra para el ruido
de una maquina que ademas sostiene Jenkins, SonarQube, el registro y los tres entornos— y aun asi lo
bastante ajustado para que una consulta mal resuelta lo cruce.

> No es un objetivo de servicio, es una referencia **relativa a este entorno**. Volver a medir seria
> lo primero al llevar esto a otra maquina.

## Estado

Un escenario, el del recorrido de lectura mas frecuente. Los de escritura con concurrencia —crear
tarjetas, mover entre listas— se anadirian sobre esta base; el `setup()` ya deja preparado lo que
necesitarian.

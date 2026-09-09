# FlowBoard

Tablero de tareas al estilo Trello: tableros con listas y tarjetas, usuarios con roles dentro de
cada tablero e historial de cambios. Por debajo hay una API REST en Spring Boot que sirve además
su propia interfaz web en React, empaquetadas en un único artefacto ejecutable, con PostgreSQL
como base de datos.

## El trabajo

Este repositorio es un Trabajo de Fin de Grado, y su objeto no es la aplicación sino **el
procedimiento de integración y despliegue continuos** que la lleva desde un cambio en una rama
hasta producción. FlowBoard es el banco de pruebas de ese procedimiento: existe para que haya algo
real que construir, verificar, empaquetar y desplegar.

Dos principios ordenan todo lo demás. El primero es que el proceso se define como código y se
versiona junto a la aplicación, así que las etapas del pipeline y la definición del servidor que
las ejecuta se revisan igual que un cambio en el código. El segundo es que el artefacto se
construye una sola vez, al integrar en `development`, y es ese mismo binario ya verificado el que
avanza hacia preproducción y producción, sin reconstrucciones por el camino.

El servidor de integración continua es Jenkins, montado desde cero como parte del trabajo. Frente
a las plataformas gestionadas cede comodidad y gana control sobre cada etapa e independencia del
proveedor, y su instalación y mantenimiento forman parte de lo que el trabajo quería demostrar.

## El escenario

Todo corre en un único equipo, en contenedores: los tres entornos de despliegue, el servidor de
Jenkins —un controlador que coordina y un agente que ejecuta—, el servidor de análisis estático y
el registro donde se publican las imágenes. Cada entorno es independiente, con su propia base de
datos y su propia configuración.

| Puerto | Qué |
|---|---|
| 8081 | Entorno de desarrollo |
| 8082 | Entorno de preproducción |
| 8083 | Entorno de producción |
| 8090 | Jenkins |
| 9000 | SonarQube |
| 5000 | Registro de imágenes |

La tabla completa, con el buzón de pruebas y los puertos que deliberadamente no se publican, está
en [`ci/README.md`](ci/README.md).

## Estructura del repositorio

```
pom.xml         POM raíz: los módulos frontend y api, en ese orden
Jenkinsfile     las etapas del pipeline, condicionadas por rama
Dockerfile      imagen de la aplicación
compose.yaml    bucle local: aplicación y PostgreSQL desde el fuente
run.sh          modo desarrollo: API en 8080 y Vite en 5173
api/            backend Spring Boot: domain, application, adapters, config
frontend/       React + TypeScript + Vite; se compila dentro del build de Maven
e2e/            pruebas de sistema con Playwright
load/           escenario de carga con k6
ci/             la infraestructura del pipeline
```

El módulo `frontend` compila a los estáticos que `api` sirve desde su propio JAR, y por eso `api`
declara una dependencia sobre él: `./mvnw clean package` produce un solo artefacto con la API y la
interfaz dentro. Como comparten origen, la interfaz llama a la API con rutas relativas y el mismo
artefacto vale para los tres entornos sin reconfigurar nada.

`e2e/` y `load/` son proyectos aparte, con sus propias dependencias, porque no se ejecutan durante
la construcción sino contra un entorno ya desplegado.

## Poner en marcha la aplicación

```bash
cp development.env.example development.env       # y rellena JWT_SECRET_KEY y la cuenta de correo

./mvnw clean package                             # un solo JAR con API e interfaz
docker compose --env-file development.env up -d  # aplicación y PostgreSQL en local
./run.sh                                         # modo desarrollo: API en 8080, Vite en 5173
```

`JWT_SECRET_KEY` es la única clave sin valor por defecto: si falta, la aplicación no arranca en
lugar de firmar los tokens con algo predecible. La cuenta de correo hace falta para completar el
registro, que envía un código de acceso.

## Ramas, entornos y promoción

Cada cambio vive en una rama de funcionalidad corta y se integra en `development` mediante una
petición de fusión. `staging` y `production` no son ramas de desarrollo: su única función es
reflejar la versión desplegada en cada entorno, y a ellas no se fusiona, se promociona con un
empuje en avance rápido.

```mermaid
flowchart LR
  F["rama de funcionalidad"] -->|petición de fusión| D["development"]
  D --> DE["desarrollo :8081"]
  D -->|avance rápido| S["staging"]
  S --> SE["preproducción :8082"]
  SE --> E2E["pruebas de sistema"]
  S -->|avance rápido| P["production"]
  P --> PE["producción :8083"]
```

Que la promoción sea deliberada es el punto: integrar en `development` no lleva a producción, y
alguien tiene que decidir qué avanza. Lo que hace vinculante al pipeline son las reglas de
protección de rama de GitHub, que exigen el estado verde de Jenkins sobre el commit. La
consecuencia es que lo único que puede llegar a `staging` o a `production` es un commit que
Jenkins ya construyó y verificó entero.

## El pipeline

Las etapas están en el [`Jenkinsfile`](Jenkinsfile) y se ejecutan o se saltan según la rama:

| Etapa | Rama de funcionalidad | `development` | `staging` y `production` |
|---|:---:|:---:|:---:|
| Preparar | sí | sí | sí |
| Construir | sí | sí | no |
| Pruebas unitarias y de arquitectura | sí | sí | no |
| Pruebas de integración | sí | sí | no |
| Análisis y puerta de calidad | sí | sí | no |
| Empaquetar y publicar | no | sí | no |
| Desplegar y comprobar | no | sí | sí |
| Pruebas de sistema | no | no | solo `staging` |

El orden no es casual: las etapas van de menor a mayor coste, para que un fallo barato se detecte
antes de pagar los caros. Promocionar se salta las verificaciones porque ese mismo commit ya se
verificó entero en `development`; lo que avanza es la imagen, identificada por la etiqueta del
commit, y por eso una promoción cuesta segundos. El proceso termina siempre consultando el estado
de salud de lo recién desplegado, que incluye la conexión con la base de datos.

## Cómo se verifica

La batería sigue el *testing trophy* y no la pirámide clásica: el peso está en las pruebas que
atraviesan el sistema, y las unitarias se reservan para la lógica que la tiene propia.

- **Análisis estático y puerta de calidad**, con SonarQube: la primera barrera y la más barata.
- **Reglas de arquitectura**, con ArchUnit: comprueban que las dependencias entre capas, la
  nomenclatura y las prácticas de implementación siguen siendo las que se decidieron.
- **Pruebas unitarias**, con JUnit y Mockito: las reglas e invariantes del modelo de dominio, que
  no necesitan infraestructura, y la orquestación de los casos de uso.
- **Pruebas de integración**, con Testcontainers: levantan un PostgreSQL real y aplican las
  migraciones, así que también verifican que el esquema y el modelo no han divergido.
- **Pruebas de comportamiento**, con Cucumber, en `api/src/test/resources/features/`: cada
  escenario entra por la API REST y cruza la autenticación, el controlador y la base de datos.
- **Pruebas de sistema**, con Playwright, en [`e2e/`](e2e/README.md): sobre preproducción ya
  desplegada, son la última puerta antes de producción.
- **Pruebas de mutación**, con PIT sobre el dominio: responden si la batería detectaría de verdad
  un error, que es lo que la cobertura no dice.
- **Pruebas de carga**, con k6, en [`load/`](load/README.md): sobre preproducción, vigilan las
  degradaciones de rendimiento que ninguna prueba funcional ve.

Las dos últimas no son etapas del pipeline sino trabajos programados: una etapa bloquea, un
trabajo programado informa, porque cuando se ejecuta ya no hay nada que detener.

## Dónde seguir leyendo

- [`Jenkinsfile`](Jenkinsfile) — las etapas del pipeline y sus condiciones.
- [`ci/README.md`](ci/README.md) — puesta en marcha de la infraestructura, análisis, despliegue,
  promoción, reversión y operación de los entornos.
- [`e2e/README.md`](e2e/README.md) — pruebas de sistema.
- [`load/README.md`](load/README.md) — pruebas de carga.

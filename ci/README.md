# Infraestructura del pipeline

Aquí está todo lo que define el proceso de integración y despliegue, versionado junto a la
aplicación.

```
ci/
├── jenkins/                servidor de integración continua: controlador y agente
├── sonarqube/              servidor de análisis estático
├── registry/               registro local de imágenes
├── environments/           definición de los tres entornos de despliegue
├── Dockerfile.artefacto    empaqueta el JAR ya verificado, sin recompilarlo
├── analyze.sh              análisis estático
├── desplegar.sh            despliegue y comprobación de salud
├── pruebas-de-sistema.sh   Playwright contra el entorno desplegado
├── pruebas-de-carga.sh     k6 contra el entorno desplegado
├── espacio-de-trabajo.sh   cálculo de rutas común a los dos anteriores
├── Jenkinsfile.revertir    job de reversión
├── Jenkinsfile.mutacion    job programado de mutación
└── Jenkinsfile.carga       job programado de carga
```

Los scripts los usan por igual una persona y el pipeline. Con dos implementaciones, la que se
usa para diagnosticar un problema acabaría dejando de reproducir la que lo provocó.

Las etapas del pipeline no están aquí sino en el [`Jenkinsfile`](../Jenkinsfile) de la raíz, para
que viajen con la rama y se revisen igual que un cambio en el código. `ci/jenkins/` es el
servidor que las ejecuta.

Los ficheros `*.env` con credenciales no se versionan; sí sus plantillas `*.env.example`.

`ci/` queda dentro del análisis de SonarQube a propósito: sus sensores de Dockerfile, de
infraestructura como código y de secretos revisan la definición del pipeline con el mismo rasero
que la aplicación.

## Puertos

| Puerto | Qué |
|---|---|
| 5000 | Registro de imágenes |
| 8080 | Bucle de trabajo local (`compose.yaml` de la raíz, `./run.sh`) |
| 8081 | Entorno de desarrollo |
| 8082 | Entorno de preproducción |
| 8083 | Entorno de producción |
| 8025 | Buzón de pruebas de preproducción |
| 8090 | Jenkins |
| 9000 | SonarQube |

El buzón de pruebas es Mailpit y solo lo lleva preproducción. Su puerto SMTP (1025) no se
publica: quien lo usa es la aplicación, por la red interna de Compose. Hace falta porque el
registro manda un código por correo, y sin él las pruebas de sistema no pasarían de la pantalla
de acceso.

Los PostgreSQL de los tres entornos tampoco publican su puerto. El del bucle local sí (5432),
porque ahí la base de datos se inspecciona a mano. El agente de Jenkins no publica ninguno: el
controlador lo alcanza por SSH por la red interna.

## Puesta en marcha

```bash
# 1. Análisis estático
cp ci/sonarqube/sonarqube.env.example ci/sonarqube/sonarqube.env
docker compose -f ci/sonarqube/compose.yaml --env-file ci/sonarqube/sonarqube.env up -d
curl -s http://localhost:9000/api/system/status          # "status":"UP"

# 2. Registro de imágenes
docker compose -f ci/registry/compose.yaml up -d
curl -s http://localhost:5000/v2/_catalog

# 3. Configuración de cada entorno, con secretos distintos en cada uno.
#    Antes del paso 4: init-secrets.sh los codifica para entregárselos a Jenkins.
for e in development staging production; do
  cp ci/environments/entorno.env.example ci/environments/$e.env    # y edítalo
done

# 4. Servidor de integración continua
./ci/jenkins/init-secrets.sh
docker compose -f ci/jenkins/compose.yaml --env-file ci/jenkins/jenkins.env up -d --build
curl -sf -o /dev/null http://localhost:8090/login && echo "Jenkins arriba"
```

`init-secrets.sh` es idempotente: crea `jenkins.env` a partir de la plantilla, lee el GID real del
grupo `docker` de la máquina, genera el par de claves con el que el controlador lanza el agente y
codifica en base64 los tres ficheros de entorno para que JCasC los declare como credenciales de
tipo fichero. Deja vacíos los tres secretos que hay que rellenar a mano: la contraseña del
administrador, el token de GitHub y el token de análisis de SonarQube.

Si más adelante editas un `ci/environments/*.env`, vuelve a ejecutar el script y recarga la
configuración. Los secretos llegan como bind mounts, así que el contenedor ve el fichero nuevo al
instante; lo único desactualizado es lo que JCasC leyó al arrancar:

```bash
./ci/jenkins/init-secrets.sh
curl -su admin:<contrasena> -X POST http://localhost:8090/configuration-as-code/reload
```

Con `jenkins.env` no basta recargar: sus variables se fijan al crear el contenedor, así que hay
que recrearlo.

```bash
docker compose -f ci/jenkins/compose.yaml --env-file ci/jenkins/jenkins.env up -d controller
```

### Los dos pasos que no automatiza nada

El aviso de SonarQube a Jenkins se configura una vez en Administration → Configuration →
Webhooks, apuntando a `http://host.docker.internal:8090/sonarqube-webhook/`, con la barra final y
con ese nombre y no `localhost`, porque quien llama es el contenedor de SonarQube. La API de
webhooks exige credenciales de administrador, que no se guardan en ningún sitio.

Las reglas de protección de rama se crean en GitHub, en Settings → Rules → Rulesets. Son dos, y
no las aplica el pipeline: el token del servidor no tiene permiso de administración, porque el
servidor vigilado no debe poder modificar su propia vigilancia. Ninguna lleva excepciones; un
bypass para el propietario dejaría fusionar en rojo.

- `verificacion-obligatoria`, sobre `development`: petición de fusión obligatoria con 0
  aprobaciones, el check `continuous-integration/jenkins/pr-merge` en verde, rama al día, y ni
  borrado ni reescritura. Ese check y no el de rama: cuando una rama tiene una petición de fusión
  abierta Jenkins construye la fusión, que publica un contexto distinto, así que exigir el de
  rama produciría una puerta imposible de satisfacer.
- `promocion-verificada`, sobre `staging` y `production`: el check
  `continuous-integration/jenkins/branch` en verde (aquí sí el de rama: no hay petición de fusión,
  se promociona con un empuje en avance rápido), sin *strict*, y ni borrado ni reescritura.

El efecto de la segunda es que lo único que puede empujarse a `staging` o `production` es un
commit que Jenkins ya construyó en verde. Un commit de fusión, por ser nuevo, no tiene estado y
GitHub lo rechaza; no lo impide *Block force pushes*, sino la ausencia de estado verde.

## Analizar

```bash
cp ci/sonarqube/analysis-token.env.example ci/sonarqube/analysis-token.env   # y pega el token
./ci/analyze.sh                  # construye, prueba y analiza
./ci/analyze.sh --skip-build     # solo el escáner, sobre los informes ya presentes en target/
```

La segunda forma es la del pipeline: las pruebas ya se han ejecutado en sus propias etapas, y
repetirlas haría además que el análisis midiese una ejecución distinta de la verificada.

El script fija la versión del escáner y lo invoca con coordenadas completas. `mvn sonar:sonar` a
secas resuelve el plugin por prefijo, lo que exige declarar `org.sonarsource.scanner.maven` en el
`settings.xml` de cada máquina y descarga la última versión en cada ejecución.

## Desplegar y promocionar

Lo hace el pipeline. El artefacto nace una sola vez, al integrar en `development`, etiquetado con
el commit; la imagen no recompila la aplicación, empaqueta el JAR que las etapas anteriores
construyeron, probaron y analizaron.

Promocionar es un avance rápido:

```bash
git fetch origin
git push origin origin/development:refs/heads/staging      # y, cuando toque, staging -> production
```

Conviene nombrar el origen explícitamente: `git push origin development:staging` empuja la rama
local, y con un clon desactualizado promociona una versión antigua sin que nada avise. La puerta
tampoco avisaría, porque ese commit está en verde: garantiza que lo promocionado ha sido
verificado, no que sea lo último.

Jenkins descubre la rama, se salta las etapas de verificación —ese commit ya se verificó entero en
`development`— y despliega la misma imagen, así que promocionar cuesta segundos. La etiqueta no se
transporta entre ejecuciones: cada rama la calcula con `git rev-parse --short HEAD`, y como el
commit es el mismo, coincide.

Se promociona con un empuje y no con una petición de fusión porque GitHub no sabe fusionar en
avance rápido desde su interfaz: siempre crea un commit nuevo, que nunca se ha construido y por
tanto no tiene estado de verificación.

Para desplegar sin pasar por el servidor está el mismo script que usa el pipeline:

```bash
ci/desplegar.sh development 7d8359e ci/environments/development.env
```

Comprueba que la imagen está en el registro, despliega recreando solo el contenedor de la
aplicación —el de la base de datos sigue en marcha, con sus datos en el volumen— y espera a que
`/actuator/health` responda `UP`. Desde dentro de un contenedor hay que pasarle
`ANFITRION_DESPLIEGUE=host.docker.internal`; afecta a `curl` y no a `docker`, cuyas órdenes las
ejecuta el demonio del anfitrión.

## Pruebas de sistema

Ejercitan la aplicación ya desplegada, por la red y con su base de datos real. Las ejecuta el
pipeline al promocionar a preproducción, y se pueden lanzar igual a mano:

```bash
ci/pruebas-de-sistema.sh
```

Corren dentro de la imagen oficial de Playwright, como contenedor hermano, y no con navegadores
instalados en el agente: así la etiqueta de la imagen fija la versión de los navegadores y no hay
que depender de que `playwright install --with-deps` reconozca la distribución del agente, que es
Debian 13. Esa etiqueta y `@playwright/test` en `e2e/package.json` tienen que ir a la par, y por
eso la dependencia está fijada exacta.

Su fallo tiene consecuencia: los builds de `development` y de `staging` publican el estado del
mismo commit con el mismo contexto, así que si estas pruebas fallan ese commit pasa a rojo y la
regla de `production` rechaza el empuje.

## Verificaciones programadas

| Job | Qué mide | Cuándo |
|---|---|---|
| Pruebas de mutación | Si la batería del dominio detectaría de verdad un error | De madrugada, `H H(2-4)` |
| Pruebas de carga | El rendimiento de preproducción sobre un recorrido que consulta datos | Después, `H H(5-6)` |

No son etapas: una etapa bloquea, un job programado informa, porque cuando se ejecuta ya no hay
nada que detener. Los horarios no se solapan, para no medir el rendimiento mientras PIT satura los
núcleos.

Esto corre en un portátil que no siempre está encendido y Jenkins no recupera las ejecuciones
perdidas, así que en la práctica ambos jobs se lanzan también a mano.

Los umbrales salen de una medición real:

- Mutación: 343 mutantes, 232 detectados (68 %), 90 sin cobertura y una fuerza de las pruebas del
  92 %. Los umbrales quedan en 65 y 88, y vigilan cosas distintas: el primero la amplitud, que
  baja al añadir dominio sin probar; el segundo la profundidad, que baja cuando una prueba
  recorre código sin comprobar su resultado. La medición anterior, antes de que el dominio
  tuviera pruebas propias, era 27 % y 73 %.
- Carga: p(95) = 5,2 ms. El umbral heredado era 500 ms y no habría detectado nada; queda en 50 ms.

## Revertir

La imagen anterior sigue en el registro, etiquetada con su commit, así que revertir es volver a
desplegarla. Desde Jenkins, en el job Revertir un entorno, eligiendo entorno y etiqueta; la
primera vez hay que lanzarlo una vez para que aparezca el formulario, porque Jenkins no conoce los
parámetros de un pipeline declarativo hasta haberlo ejecutado.

A mano:

```bash
curl -s http://localhost:5000/v2/flowboard/tags/list        # etiquetas disponibles
ci/desplegar.sh production <etiqueta-anterior> ci/environments/production.env
```

La base de datos no se revierte: las migraciones de Flyway ya aplicadas siguen aplicadas. Volver a
una imagen anterior funciona mientras su modelo siga siendo compatible con el esquema actual, que
es el caso de una migración aditiva. Por eso las migraciones se añaden y nunca se editan.

Y la rama sigue apuntando a la versión defectuosa: la próxima ejecución del pipeline volvería a
desplegarla.

## Operación

Los tres entornos comparten `compose.entorno.yaml`; el entorno y su puerto llegan por variables,
que es lo que pone `ci/desplegar.sh`. Preproducción añade además `compose.staging.yaml`.

```bash
# Estado de un entorno
ENTORNO=development PUERTO=8081 docker compose -f ci/environments/compose.entorno.yaml \
        --env-file ci/environments/development.env ps

# Registros de la aplicación
ENTORNO=development PUERTO=8081 docker compose -f ci/environments/compose.entorno.yaml \
        --env-file ci/environments/development.env logs -f app

# Parar sin perder datos; con -v se borran también
ENTORNO=development PUERTO=8081 docker compose -f ci/environments/compose.entorno.yaml \
        --env-file ci/environments/development.env down
```

`--env-file` es obligatorio y va antes del subcomando: Compose solo carga automáticamente un
fichero llamado `.env`.

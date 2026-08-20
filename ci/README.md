# Infraestructura del pipeline

Todo lo que define el proceso de integración y despliegue vive aquí, versionado junto a la
aplicación. Es una exigencia de §1.1 del diseño: *el proceso se define como código y se
versiona junto con la aplicación, de modo que el propio flujo de despliegue evoluciona con
el proyecto y queda sujeto al mismo control de cambios*.

```
ci/
├── sonarqube/      servidor de análisis estático (§2.2)
├── registry/       registro local de imágenes (§1.4)
└── environments/   los tres entornos de despliegue (§3.2)
```

Los ficheros `*.env` con credenciales **no** se versionan; se versionan sus plantillas
`*.env.example`. Cópialas y rellénalas antes de levantar nada.

> `ci/` queda **dentro** del análisis de SonarQube, a propósito: sus sensores de Dockerfile,
> de infraestructura como código y de secretos comprueban la definición del pipeline con el
> mismo rasero que la aplicación.

---

## Puertos

| Puerto | Qué |
|---|---|
| 5000 | Registro de imágenes |
| 8080 | Bucle de trabajo local (`compose.yaml` de la raíz, `./run.sh`) |
| 8081 | Entorno de **desarrollo** |
| 8082 | Entorno de **preproducción** |
| 8083 | Entorno de **producción** |
| 9000 | SonarQube |

Los contenedores de PostgreSQL de los tres entornos **no publican** su puerto: la
aplicación los alcanza por la red interna de Compose. El del bucle local sí lo publica
(5432), porque ahí la base de datos se inspecciona a mano.

---

## Puesta en marcha

```bash
# 1. Análisis estático
cp ci/sonarqube/sonarqube.env.example ci/sonarqube/sonarqube.env
docker compose -f ci/sonarqube/compose.yaml --env-file ci/sonarqube/sonarqube.env up -d
curl -s http://localhost:9000/api/system/status          # "status":"UP"

# 2. Registro de imágenes
docker compose -f ci/registry/compose.yaml up -d
curl -s http://localhost:5000/v2/_catalog

# 3. Configuración de cada entorno (secretos DISTINTOS en cada uno)
for e in development staging production; do
  cp ci/environments/$e.env.example ci/environments/$e.env    # y edítalo
done
```

## Analizar

```bash
cp ci/sonarqube/analysis-token.env.example ci/sonarqube/analysis-token.env   # y pega el token
./ci/analyze.sh
```

El script **fija la versión del escáner** y lo invoca con coordenadas completas. `mvn sonar:sonar`
a secas no sirve: resuelve el plugin por prefijo, lo que exige declarar
`org.sonarsource.scanner.maven` en los `pluginGroups` del `settings.xml` de cada máquina —si no,
falla con `No plugin found for prefix 'sonar'`— y además descargaría la última versión disponible
en cada ejecución. La etapa de análisis del futuro Jenkinsfile llamará a este mismo script.

## Construir y promocionar

El artefacto se construye **una sola vez** y es esa misma imagen la que avanza entre
entornos, identificada por su etiqueta (§1.4).

```bash
TAG=$(git rev-parse --short HEAD)
docker build -t localhost:5000/flowboard:$TAG .
docker push localhost:5000/flowboard:$TAG

# Promocionar = poner esa etiqueta en el fichero del entorno y levantar
sed -i "s/^IMAGE_TAG=.*/IMAGE_TAG=$TAG/" ci/environments/development.env
docker compose -f ci/environments/compose.development.yaml \
               --env-file ci/environments/development.env up -d
curl -fsS http://localhost:8081/actuator/health
```

`docker compose up -d` con una `IMAGE_TAG` distinta aplica la estrategia de **recreación**
(§3.3): sustituye el contenedor de la aplicación y deja en marcha el de la base de datos,
cuyos datos permanecen en el volumen.

## Revertir

La imagen anterior sigue en el registro (§3.5). Revertir es poner su etiqueta y volver a
levantar:

```bash
curl -s http://localhost:5000/v2/flowboard/tags/list      # etiquetas disponibles
sed -i "s/^IMAGE_TAG=.*/IMAGE_TAG=<etiqueta-anterior>/" ci/environments/production.env
docker compose -f ci/environments/compose.production.yaml \
               --env-file ci/environments/production.env up -d
```

## Operación

```bash
# Estado de un entorno
docker compose -f ci/environments/compose.<entorno>.yaml \
               --env-file ci/environments/<entorno>.env ps

# Registros de la aplicación
docker compose -f ci/environments/compose.<entorno>.yaml \
               --env-file ci/environments/<entorno>.env logs -f app

# Parar sin perder datos
docker compose -f ci/environments/compose.<entorno>.yaml \
               --env-file ci/environments/<entorno>.env down

# Parar Y BORRAR los datos del entorno
docker compose ... down -v
```

> `--env-file` es obligatorio y va **antes** del subcomando: Compose solo carga
> automáticamente un fichero llamado `.env`.

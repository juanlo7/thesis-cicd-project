#!/usr/bin/env bash
#
# Análisis estático del proyecto contra la instancia propia de SonarQube (§2.2 del diseño).
#
# Existe como script versionado, y no como un comando en la documentación, por dos motivos:
#
#   1. La versión del escáner queda FIJADA. `mvn sonar:sonar` resuelve el plugin por prefijo,
#      lo que exige declarar `org.sonarsource.scanner.maven` en los pluginGroups del
#      settings.xml de cada máquina —si no, falla con "No plugin found for prefix 'sonar'"— y
#      además descarga la última versión disponible en cada ejecución. Ninguna de las dos cosas
#      es aceptable en un pipeline reproducible (§1.1). Se invoca con coordenadas completas y
#      versión explícita.
#
#   2. Cuando exista el Jenkinsfile, la etapa de análisis llamará a este mismo script, de modo
#      que analizar en local y analizar en el pipeline sean literalmente lo mismo.
#
# El orden importa: `verify` ejecuta las pruebas con el agente de JaCoCo y genera el informe
# (enganchado a la fase `verify`), y a continuación el escáner lo recoge y lo envía.
#
#   ./ci/analyze.sh                 # uso local: construye, prueba y analiza
#   ./ci/analyze.sh --skip-build    # uso en el pipeline: solo el escáner
#
# `--skip-build` existe porque en el pipeline las pruebas ya se han ejecutado en sus propias
# etapas (§1.2): repetirlas aquí duplicaría varios minutos de trabajo y, lo que es peor, haría
# que el análisis midiese una ejecución distinta de la que se ha verificado. Con la opción, el
# escáner se limita a recoger los informes que ya están en `target/`.
#
# Credenciales: se leen de ci/sonarqube/analysis-token.env (ignorado por git). En el pipeline
# llegarán como variables de entorno desde las credenciales de Jenkins, que tienen precedencia.

set -euo pipefail

SONAR_SCANNER_VERSION="5.7.0.6970"

SKIP_BUILD=false
if [[ "${1:-}" == "--skip-build" ]]; then
  SKIP_BUILD=true
  shift
fi

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
TOKEN_FILE="$REPO_ROOT/ci/sonarqube/analysis-token.env"

if [[ -z "${SONAR_TOKEN:-}" && -f "$TOKEN_FILE" ]]; then
  set -a; . "$TOKEN_FILE"; set +a
fi

: "${SONAR_TOKEN:?falta SONAR_TOKEN: copia ci/sonarqube/analysis-token.env.example a .env y rellenalo}"
: "${SONAR_HOST_URL:=http://localhost:9000}"

if ! curl -sf "$SONAR_HOST_URL/api/system/status" | grep -q '"status":"UP"'; then
  echo "El servidor de SonarQube no responde UP en $SONAR_HOST_URL" >&2
  echo "Levantalo con:" >&2
  echo "  docker compose -f ci/sonarqube/compose.yaml --env-file ci/sonarqube/sonarqube.env up -d" >&2
  exit 1
fi

# La clave y el nombre del proyecto salen de las propiedades del POM raíz; no se pasan por
# línea de comandos a propósito, para que no puedan divergir entre una ejecución y otra.
cd "$REPO_ROOT"

# Sin la opción, se construye y se prueba todo antes de analizar. Con ella, únicamente el
# objetivo del escáner: los informes de JaCoCo, Surefire y Failsafe ya existen en `target/`.
if [[ "$SKIP_BUILD" == true ]]; then
  PHASES=()
else
  PHASES=(clean verify)
fi

exec ./mvnw "${PHASES[@]}" \
  "org.sonarsource.scanner.maven:sonar-maven-plugin:${SONAR_SCANNER_VERSION}:sonar" \
  -Dsonar.host.url="$SONAR_HOST_URL" \
  -Dsonar.token="$SONAR_TOKEN" \
  "$@"

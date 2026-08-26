#!/usr/bin/env bash
#
# Analisis estatico contra la instancia propia de SonarQube.
#
#   ./ci/analyze.sh                 # construye, prueba y analiza
#   ./ci/analyze.sh --skip-build    # solo el escaner: en el pipeline las pruebas ya se han hecho
#
# El escaner se invoca con coordenadas y version completas: `mvn sonar:sonar` resuelve el plugin
# por prefijo, lo que exige tocar el settings.xml de cada maquina y descarga la ultima version.
#
# El token se lee de ci/sonarqube/analysis-token.env; en el pipeline llega por el entorno.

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

# La clave y el nombre del proyecto salen de las propiedades del POM raiz
cd "$REPO_ROOT"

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

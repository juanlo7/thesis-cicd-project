#!/usr/bin/env bash
#
# Despliega una etiqueta de la imagen de FlowBoard en un entorno y espera a que responda UP.
#
#   ci/desplegar.sh <entorno> <etiqueta> <fichero-de-entorno>
#   ci/desplegar.sh development 7d8359e ci/environments/development.env
#
# Lo usan la etapa de despliegue del Jenkinsfile, el job de reversion y quien despliegue a mano.

set -euo pipefail

uso() {
  cat >&2 <<'FIN'
Uso: ci/desplegar.sh <entorno> <etiqueta> <fichero-de-entorno>

  entorno              development | staging | production
  etiqueta             etiqueta de la imagen; es el commit corto
  fichero-de-entorno   ruta al *.env del entorno (contrasenas y clave de firma)

Variable opcional:
  ANFITRION_DESPLIEGUE  nombre con el que se alcanza el anfitrion. Por defecto `localhost`.
                        Desde dentro del agente de Jenkins hay que pasar `host.docker.internal`.
FIN
  exit 2
}

[[ $# -eq 3 ]] || uso

ENTORNO="$1"
ETIQUETA="$2"
ENV_FILE="$3"

case "$ENTORNO" in
  development) PUERTO=8081 ;;
  staging)     PUERTO=8082 ;;
  production)  PUERTO=8083 ;;
  *) echo "Entorno desconocido: '$ENTORNO'. Esperaba development, staging o production." >&2
     exit 2 ;;
esac

RAIZ="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
ANFITRION="${ANFITRION_DESPLIEGUE:-localhost}"

FICHEROS=(-f "$RAIZ/ci/environments/compose.entorno.yaml")
# Preproduccion anade el buzon de pruebas
if [[ "$ENTORNO" == staging ]]; then
  FICHEROS+=(-f "$RAIZ/ci/environments/compose.staging.yaml")
fi

[[ -s "$ENV_FILE" ]] || { echo "El fichero de entorno '$ENV_FILE' no existe o esta vacio." >&2; exit 2; }

compose() {
  # Compose da prioridad al entorno sobre --env-file, asi que la etiqueta y el destino los decide
  # quien despliega y el fichero del entorno sirve para cualquier version sin editarlo
  ENTORNO="$ENTORNO" PUERTO="$PUERTO" IMAGE_TAG="$ETIQUETA" \
    docker compose "${FICHEROS[@]}" --env-file "$ENV_FILE" "$@"
}

echo "==> Comprobando que flowboard:$ETIQUETA esta en el registro"
if ! curl -fsS -o /dev/null \
     -H 'Accept: application/vnd.docker.distribution.manifest.v2+json' \
     "http://$ANFITRION:5000/v2/flowboard/manifests/$ETIQUETA"; then
  cat >&2 <<FIN
No existe la imagen flowboard:$ETIQUETA en el registro. La imagen se construye al integrar en
development, asi que este commit tendria que haber pasado antes por ahi. Etiquetas disponibles:

  curl -s http://$ANFITRION:5000/v2/flowboard/tags/list
FIN
  exit 1
fi

echo "==> Desplegando flowboard:$ETIQUETA en $ENTORNO"
compose up -d

# Se exige "status":"UP" y no un 200 cualquiera: el estado agregado incluye la base de datos
echo "==> Esperando a que $ENTORNO responda UP"
INTENTOS=30
ESPERA=5
for i in $(seq 1 "$INTENTOS"); do
  if curl -fsS "http://$ANFITRION:$PUERTO/actuator/health" 2>/dev/null | grep -q '"status":"UP"'; then
    echo "==> $ENTORNO sano tras $i intento(s) ($(( i * ESPERA )) s)"
    exit 0
  fi
  sleep "$ESPERA"
done

echo "El entorno $ENTORNO no ha respondido UP en $(( INTENTOS * ESPERA )) s." >&2
echo "--- estado agregado ---" >&2
curl -sS "http://$ANFITRION:$PUERTO/actuator/health" >&2 || true
echo >&2
echo "--- ultimas lineas de la aplicacion ---" >&2
compose logs --tail 120 app >&2 || true
exit 1

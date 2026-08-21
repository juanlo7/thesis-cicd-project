#!/usr/bin/env bash
#
# Despliega una etiqueta concreta de la imagen de FlowBoard en un entorno y comprueba que el
# servicio queda operativo.
#
#   ci/desplegar.sh <entorno> <etiqueta> <fichero-de-entorno>
#   ci/desplegar.sh development 7d8359e ci/environments/development.env
#
# Existe como script versionado, y no como pasos escritos dentro del Jenkinsfile, por la misma
# razon que ci/analyze.sh: asi desplegar a mano y desplegar desde el pipeline son literalmente
# la misma operacion. Si fueran dos implementaciones, una de las dos acabaria divergiendo, y la
# que se usa para diagnosticar un problema dejaria de reproducir la que lo provoco.
#
# Lo usan tres sitios: la etapa de despliegue del Jenkinsfile, el job de reversion
# (ci/Jenkinsfile.revertir) y la persona que necesite desplegar sin pasar por el servidor.
#
# Hace tres cosas, en este orden, y se detiene en la primera que falle:
#
#   1. Comprobar que la imagen existe en el registro. Es el guardian de "promocionar y no
#      reconstruir" (§1.4): si el artefacto no esta, el fallo se produce aqui y con un mensaje
#      que dice por que, en lugar de mas tarde en un `docker compose` incapaz de descargarla.
#   2. Desplegar, con la estrategia de recreacion de §3.3: se sustituye el contenedor de la
#      aplicacion y el de la base de datos sigue en marcha, con sus datos en el volumen.
#   3. Comprobar la salud (§3.5), porque el riesgo de un despliegue automatizado no es solo
#      que falle, sino que falle en silencio.

set -euo pipefail

uso() {
  cat >&2 <<'FIN'
Uso: ci/desplegar.sh <entorno> <etiqueta> <fichero-de-entorno>

  entorno              development | staging | production
  etiqueta             etiqueta de la imagen; es el commit corto
  fichero-de-entorno   ruta al *.env del entorno (contrasenas y clave de firma)

Variable opcional:
  ANFITRION_DESPLIEGUE  nombre con el que se alcanza el anfitrion. Por defecto `localhost`,
                        que es lo correcto al ejecutar el script EN la maquina. Desde dentro
                        de un contenedor --el agente de Jenkins-- hay que pasarle
                        `host.docker.internal`, porque alli `localhost` es el del propio
                        contenedor y no el de la maquina.
FIN
  exit 2
}

[[ $# -eq 3 ]] || uso

ENTORNO="$1"
ETIQUETA="$2"
ENV_FILE="$3"

# Correspondencia entre entorno y puerto publicado (§1.4, y la tabla de ci/README.md).
case "$ENTORNO" in
  development) PUERTO=8081 ;;
  staging)     PUERTO=8082 ;;
  production)  PUERTO=8083 ;;
  *) echo "Entorno desconocido: '$ENTORNO'. Esperaba development, staging o production." >&2
     exit 2 ;;
esac

RAIZ="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
COMPOSE="$RAIZ/ci/environments/compose.$ENTORNO.yaml"
ANFITRION="${ANFITRION_DESPLIEGUE:-localhost}"

[[ -f "$COMPOSE" ]] || { echo "No existe $COMPOSE" >&2; exit 2; }
[[ -s "$ENV_FILE" ]] || { echo "El fichero de entorno '$ENV_FILE' no existe o esta vacio." >&2; exit 2; }

compose() {
  # IMAGE_TAG viaja en el entorno del proceso y no dentro del fichero. Compose da prioridad al
  # entorno sobre --env-file, de modo que la etiqueta la decide quien despliega y el fichero
  # conserva solo lo que es propio del entorno. Es lo que permite que el mismo fichero sirva
  # para cualquier version sin editarlo.
  IMAGE_TAG="$ETIQUETA" docker compose -f "$COMPOSE" --env-file "$ENV_FILE" "$@"
}

# --- 1. El artefacto tiene que existir ----------------------------------------------------
echo "==> Comprobando que flowboard:$ETIQUETA esta en el registro"
if ! curl -fsS -o /dev/null \
     -H 'Accept: application/vnd.docker.distribution.manifest.v2+json' \
     "http://$ANFITRION:5000/v2/flowboard/manifests/$ETIQUETA"; then
  cat >&2 <<FIN
No existe la imagen flowboard:$ETIQUETA en el registro.

La imagen se construye una sola vez, al integrar en development, y lo que avanza entre
entornos es siempre esa misma imagen (§1.4). Si estas promocionando, este commit tendria que
haber pasado antes por development. Etiquetas disponibles:

  curl -s http://$ANFITRION:5000/v2/flowboard/tags/list
FIN
  exit 1
fi

# --- 2. Desplegar -------------------------------------------------------------------------
echo "==> Desplegando flowboard:$ETIQUETA en $ENTORNO"
compose up -d

# --- 3. Comprobar la salud ----------------------------------------------------------------
# Se exige "status":"UP" y no un 200 cualquiera. El estado agregado de Actuator incluye la
# conexion con la base de datos: una aplicacion que ha arrancado pero no alcanza sus datos
# esta fuera de servicio aunque su proceso siga vivo, y ahi responde 503 con estado DOWN.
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
# Sin este volcado, el sintoma seria un tiempo de espera agotado sin ninguna causa a la vista,
# que es el peor error posible de diagnosticar.
compose logs --tail 120 app >&2 || true
exit 1

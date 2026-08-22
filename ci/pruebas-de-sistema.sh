#!/usr/bin/env bash
#
# Ejecuta las pruebas de sistema (Playwright) contra un entorno ya desplegado.
#
#   ci/pruebas-de-sistema.sh [entorno]        # por defecto, staging
#
# Existe como script versionado, y no como pasos dentro del Jenkinsfile, por la misma razon que
# ci/analyze.sh y ci/desplegar.sh: que ejecutarlas a mano y ejecutarlas desde el pipeline sea la
# misma operacion. Si fueran dos implementaciones, la que se usa para diagnosticar un fallo
# acabaria dejando de reproducir la que lo provoco.
#
# POR QUE UN CONTENEDOR Y NO NAVEGADORES EN EL AGENTE
#
# La imagen del agente es Debian 13 (trixie), y `playwright install --with-deps` solo conoce una
# lista concreta de distribuciones: si no la reconoce, hay que mantener a mano la lista de
# bibliotecas de los navegadores, que es justo el tipo de dependencia fragil que este proyecto ha
# evitado en todo lo demas. La imagen oficial las trae resueltas y, sobre todo, FIJA LA VERSION DE
# LOS NAVEGADORES EN SU ETIQUETA, coherente con fijar todas las demas versiones del montaje.
#
# La etiqueta tiene que casar con la version de @playwright/test de e2e/package.json. Al cambiar
# una hay que cambiar la otra; por eso la dependencia esta fijada exacta y no con `^`.
PLAYWRIGHT_IMAGEN="${PLAYWRIGHT_IMAGEN:-mcr.microsoft.com/playwright:v1.62.1-noble}"

set -euo pipefail

ENTORNO="${1:-staging}"

case "$ENTORNO" in
  development) PUERTO=8081 ;;
  staging)     PUERTO=8082 ;;
  production)  PUERTO=8083 ;;
  *) echo "Entorno desconocido: '$ENTORNO'. Esperaba development, staging o production." >&2
     exit 2 ;;
esac

# Solo preproduccion lleva buzon de pruebas, que es lo que permite completar el registro. En los
# demas entornos la bateria no podria pasar de la pantalla de acceso.
if [[ "$ENTORNO" != "staging" ]]; then
  echo "Las pruebas de sistema necesitan el buzon de pruebas, que solo tiene preproduccion." >&2
  echo "Ejecutalas contra staging." >&2
  exit 2
fi

RAIZ="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
# Quien lee estas direcciones es el contenedor de Playwright, no quien lanza el script, asi que
# el anfitrion se nombra SIEMPRE `host.docker.internal` --resuelto por el --add-host de abajo--,
# tanto si esto corre en el agente como en la maquina. Es la diferencia con ci/desplegar.sh, cuyo
# `curl` si corre donde se le llama y por eso alli el valor por defecto es `localhost`.
ANFITRION="${ANFITRION_PRUEBAS:-host.docker.internal}"

# --- Donde estan los ficheros, visto por el demonio -----------------------------------------
# Bajo Docker-outside-of-Docker el demonio es el del anfitrion y NO entiende las rutas de dentro
# del agente: montarle "$RAIZ/e2e" le haria buscar esa ruta en la maquina, donde no existe. El
# espacio de trabajo del agente vive en un volumen con nombre, asi que se monta ESE, y se calcula
# que parte de la ruta actual cuelga de el.
#
# Cuando el script se lanza a mano en la maquina, no hay volumen que valga y se monta la ruta
# directamente, que alli si significa lo que parece.
if [[ -n "${WORKSPACE:-}" && "$RAIZ" == /home/jenkins/agent/* ]]; then
  VOLUMEN="$(docker volume ls --format '{{.Name}}' | grep -E 'agent-workspace$' | head -1)"
  [[ -n "$VOLUMEN" ]] || { echo "No se encontro el volumen del espacio de trabajo del agente." >&2; exit 1; }
  RELATIVA="${RAIZ#/home/jenkins/agent/}"
  MONTAJE=(-v "$VOLUMEN:/agente" -w "/agente/$RELATIVA/e2e")
  echo "==> Espacio de trabajo: volumen $VOLUMEN, subruta $RELATIVA/e2e"
else
  MONTAJE=(-v "$RAIZ:/proyecto" -w "/proyecto/e2e")
  echo "==> Espacio de trabajo: $RAIZ/e2e"
fi

echo "==> Pruebas de sistema contra $ENTORNO ($ANFITRION:$PUERTO)"

docker run --rm \
  "${MONTAJE[@]}" \
  `# El agente corre como jenkins (1000:1000). Sin esto, los informes y los rastros quedarian` \
  `# de root en un volumen compartido y cleanWs() no podria borrarlos al terminar el build.` \
  --user "$(id -u):$(id -g)" \
  `# Las pruebas atacan el PUERTO PUBLICADO, como lo haria una persona, no la red interna de` \
  `# Compose. Desde dentro de un contenedor el anfitrion se nombra host.docker.internal.` \
  --add-host "host.docker.internal:host-gateway" \
  -e "BASE_URL=http://$ANFITRION:$PUERTO" \
  -e "MAILPIT_URL=http://$ANFITRION:8025" \
  `# CI activa el reintento unico, el informe JUnit y la prohibicion de pruebas marcadas .only` \
  -e CI=1 \
  `# npx y npm necesitan un HOME escribible; el del usuario 1000 no existe en esta imagen.` \
  -e HOME=/tmp \
  -e npm_config_cache=/tmp/.npm \
  "$PLAYWRIGHT_IMAGEN" \
  sh -ec 'npm ci --no-audit --no-fund && npx playwright test'

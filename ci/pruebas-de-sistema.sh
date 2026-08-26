#!/usr/bin/env bash
#
# Ejecuta las pruebas de sistema (Playwright) contra preproduccion, ya desplegada.
#
#   ci/pruebas-de-sistema.sh

set -euo pipefail

# La etiqueta fija la version de los navegadores y tiene que casar con la de @playwright/test en
# e2e/package.json; por eso alli la dependencia esta fijada exacta y no con `^`
PLAYWRIGHT_IMAGEN="${PLAYWRIGHT_IMAGEN:-mcr.microsoft.com/playwright:v1.62.1-noble}"

# Solo preproduccion lleva buzon de pruebas, y sin el la bateria no pasa de la pantalla de acceso
ENTORNO="${1:-staging}"
if [[ "$ENTORNO" != "staging" ]]; then
  echo "Las pruebas de sistema necesitan el buzon de pruebas, que solo tiene preproduccion." >&2
  exit 2
fi
PUERTO=8082

# Quien lee esta direccion es el contenedor de Playwright, no quien lanza el script
ANFITRION="${ANFITRION_PRUEBAS:-host.docker.internal}"

source "$(dirname "${BASH_SOURCE[0]}")/espacio-de-trabajo.sh"
montaje_del_proyecto e2e

echo "==> Pruebas de sistema contra $ENTORNO ($ANFITRION:$PUERTO)"

docker run --rm \
  "${MONTAJE[@]}" \
  `# El agente corre como jenkins (1000:1000); si no, los informes quedarian de root y cleanWs() no podria borrarlos` \
  --user "$(id -u):$(id -g)" \
  --add-host "host.docker.internal:host-gateway" \
  -e "BASE_URL=http://$ANFITRION:$PUERTO" \
  -e "MAILPIT_URL=http://$ANFITRION:8025" \
  -e CI=1 \
  `# npx y npm necesitan un HOME escribible; el del usuario 1000 no existe en esta imagen` \
  -e HOME=/tmp \
  -e npm_config_cache=/tmp/.npm \
  "$PLAYWRIGHT_IMAGEN" \
  sh -ec 'npm ci --no-audit --no-fund && npx playwright test'

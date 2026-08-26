#!/usr/bin/env bash
#
# Ejecuta las pruebas de carga (k6) contra preproduccion.
#
#   ci/pruebas-de-carga.sh [escenario]        # por defecto, load/smoke-load.js

set -euo pipefail

K6_IMAGEN="${K6_IMAGEN:-grafana/k6:1.4.0}"

ESCENARIO="${1:-load/smoke-load.js}"

# Preproduccion, y solo preproduccion: el escenario completa el registro, que necesita el buzon
PUERTO=8082

# Quien lee esta direccion es el contenedor de k6, no quien lanza el script
ANFITRION="${ANFITRION_PRUEBAS:-host.docker.internal}"

source "$(dirname "${BASH_SOURCE[0]}")/espacio-de-trabajo.sh"
montaje_del_proyecto

[[ -f "$RAIZ/$ESCENARIO" ]] || { echo "No existe el escenario $ESCENARIO" >&2; exit 2; }

echo "==> Carga contra preproduccion ($ANFITRION:$PUERTO), escenario $ESCENARIO"

docker run --rm \
  "${MONTAJE[@]}" \
  --user "$(id -u):$(id -g)" \
  --add-host "host.docker.internal:host-gateway" \
  -e "BASE_URL=http://$ANFITRION:$PUERTO" \
  -e "MAILPIT_URL=http://$ANFITRION:8025" \
  "$K6_IMAGEN" \
  run --summary-export=load/resumen.json "$ESCENARIO"

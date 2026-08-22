#!/usr/bin/env bash
#
# Ejecuta las pruebas de carga (k6) contra el entorno de preproduccion.
#
#   ci/pruebas-de-carga.sh [escenario]        # por defecto, load/smoke-load.js
#
# Mismo planteamiento que ci/pruebas-de-sistema.sh, y por las mismas razones: script versionado
# para que lanzarlas a mano y lanzarlas desde el job programado sean la misma operacion, y
# contenedor hermano con la imagen oficial en lugar de instalar la herramienta en el agente.
#
# k6 no es una dependencia del proyecto sino un binario suelto, asi que meterlo en la imagen del
# agente significaria mantener su version a mano. Con la imagen oficial, la version esta fijada
# en la etiqueta como todo lo demas del montaje.
K6_IMAGEN="${K6_IMAGEN:-grafana/k6:1.4.0}"

set -euo pipefail

ESCENARIO="${1:-load/smoke-load.js}"

# Preproduccion, y solo preproduccion. El escenario se autentica, y para eso necesita completar el
# registro, que solo funciona donde hay buzon de pruebas. Ademas, poner carga sobre produccion
# seria justo lo que estas pruebas existen para evitar.
PUERTO=8082
RAIZ="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

# Quien lee estas direcciones es el contenedor de k6, no quien lanza el script, asi que el
# anfitrion se nombra siempre `host.docker.internal`.
ANFITRION="${ANFITRION_PRUEBAS:-host.docker.internal}"

# Bajo Docker-outside-of-Docker el demonio no entiende las rutas del agente. Es el mismo calculo
# que hace ci/pruebas-de-sistema.sh; a estas alturas es un patron asentado del montaje.
if [[ -n "${WORKSPACE:-}" && "$RAIZ" == /home/jenkins/agent/* ]]; then
  VOLUMEN="$(docker volume ls --format '{{.Name}}' | grep -E 'agent-workspace$' | head -1)"
  [[ -n "$VOLUMEN" ]] || { echo "No se encontro el volumen del espacio de trabajo del agente." >&2; exit 1; }
  RELATIVA="${RAIZ#/home/jenkins/agent/}"
  MONTAJE=(-v "$VOLUMEN:/agente" -w "/agente/$RELATIVA")
  echo "==> Espacio de trabajo: volumen $VOLUMEN, subruta $RELATIVA"
else
  MONTAJE=(-v "$RAIZ:/proyecto" -w "/proyecto")
  echo "==> Espacio de trabajo: $RAIZ"
fi

[[ -f "$RAIZ/$ESCENARIO" ]] || { echo "No existe el escenario $ESCENARIO" >&2; exit 2; }

echo "==> Carga contra preproduccion ($ANFITRION:$PUERTO), escenario $ESCENARIO"

docker run --rm \
  "${MONTAJE[@]}" \
  `# El agente corre como jenkins (1000:1000): sin esto, el resumen quedaria de root en un` \
  `# volumen compartido y cleanWs() no podria borrarlo.` \
  --user "$(id -u):$(id -g)" \
  --add-host "host.docker.internal:host-gateway" \
  -e "BASE_URL=http://$ANFITRION:$PUERTO" \
  -e "MAILPIT_URL=http://$ANFITRION:8025" \
  "$K6_IMAGEN" \
  `# El resumen en JSON queda como artefacto del build: es lo que permite comparar una ejecucion` \
  `# con la anterior, que es de lo que trata detectar una degradacion.` \
  run --summary-export=load/resumen.json "$ESCENARIO"

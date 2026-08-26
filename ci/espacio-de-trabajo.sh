#!/usr/bin/env bash
#
# Calcula el montaje con el que un contenedor hermano ve el directorio del proyecto.
#
#   montaje_del_proyecto [subruta]   ->  deja el resultado en el array MONTAJE
#
# Bajo Docker-outside-of-Docker el demonio es el del anfitrion y no entiende las rutas de dentro
# del agente: el espacio de trabajo vive en un volumen con nombre, asi que se monta ese volumen y
# se calcula que parte de la ruta actual cuelga de el. Lanzado a mano en la maquina, la ruta si
# significa lo que parece y se monta directamente.

montaje_del_proyecto() {
  local subruta="${1:-}"
  local raiz="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

  if [[ -n "${WORKSPACE:-}" && "$raiz" == /home/jenkins/agent/* ]]; then
    local volumen
    volumen="$(docker volume ls --format '{{.Name}}' | grep -E 'agent-workspace$' | head -1)"
    [[ -n "$volumen" ]] || { echo "No se encontro el volumen del espacio de trabajo del agente." >&2; return 1; }
    local relativa="${raiz#/home/jenkins/agent/}"
    MONTAJE=(-v "$volumen:/agente" -w "/agente/$relativa${subruta:+/$subruta}")
    echo "==> Espacio de trabajo: volumen $volumen, subruta $relativa${subruta:+/$subruta}"
  else
    MONTAJE=(-v "$raiz:/proyecto" -w "/proyecto${subruta:+/$subruta}")
    echo "==> Espacio de trabajo: $raiz${subruta:+/$subruta}"
  fi
  RAIZ="$raiz"
}

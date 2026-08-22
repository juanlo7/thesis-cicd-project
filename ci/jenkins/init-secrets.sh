#!/usr/bin/env bash
#
# Prepara los secretos del servidor de integración continua.
#
# Existe como script versionado y no como una lista de pasos en la documentación porque uno de
# esos pasos —generar el par de claves del agente y repartirlo entre dos sitios distintos— es
# exactamente el tipo de operación manual que acaba haciéndose mal. Con esto, levantar Jenkins
# desde cero en otra máquina es reproducible, que es lo que exige §1.1.
#
# No genera ni inventa credenciales ajenas: el token de GitHub y el de SonarQube hay que
# pegarlos. El script se limita a crear los ficheros con los permisos correctos y a avisar de
# lo que falta.
#
#   ./ci/jenkins/init-secrets.sh
#
# Es idempotente: no sobrescribe nada que ya exista.

set -euo pipefail

JENKINS_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
SECRETS_DIR="$JENKINS_DIR/secrets"
ENV_FILE="$JENKINS_DIR/jenkins.env"

mkdir -p "$SECRETS_DIR"
chmod 700 "$SECRETS_DIR"

# --- Fichero de configuración -----------------------------------------------------------
if [[ ! -f "$ENV_FILE" ]]; then
  cp "$JENKINS_DIR/jenkins.env.example" "$ENV_FILE"
  echo "Creado ci/jenkins/jenkins.env a partir de la plantilla."
fi

# --- GID del grupo docker del anfitrión ---------------------------------------------------
# Se comprueba siempre, no solo al crear el fichero: es el error más silencioso de todo el
# montaje. El socket pertenece al grupo por NÚMERO, no por nombre.
HOST_DOCKER_GID="$(getent group docker | cut -d: -f3 || true)"
if [[ -n "$HOST_DOCKER_GID" ]]; then
  if grep -q '^DOCKER_GID=' "$ENV_FILE"; then
    sed -i "s/^DOCKER_GID=.*/DOCKER_GID=$HOST_DOCKER_GID/" "$ENV_FILE"
  else
    echo "DOCKER_GID=$HOST_DOCKER_GID" >> "$ENV_FILE"
  fi
  echo "GID del grupo docker del anfitrión: $HOST_DOCKER_GID"
else
  echo "AVISO: no existe un grupo 'docker' en esta máquina. Revisa DOCKER_GID a mano." >&2
fi

# --- Par de claves del agente --------------------------------------------------------------
# ed25519 y no RSA: claves cortas, rápidas y sin necesidad de elegir tamaño. Sin frase de paso,
# porque el lanzador SSH de Jenkins la usa sin intervención humana; la protección real es que la
# clave solo sirve para entrar en un contenedor de una red privada del propio anfitrión.
KEY="$SECRETS_DIR/agent_ssh_key"
if [[ ! -f "$KEY" ]]; then
  ssh-keygen -t ed25519 -N '' -C 'jenkins-controller-to-agent' -f "$KEY" >/dev/null
  echo "Generado el par de claves del agente."
fi
chmod 600 "$KEY"

PUBKEY="$(cat "$KEY.pub")"
if grep -q '^AGENT_SSH_PUBKEY=' "$ENV_FILE"; then
  # La clave pública lleva '/' y '+': se usa '|' como separador en sed.
  sed -i "s|^AGENT_SSH_PUBKEY=.*|AGENT_SSH_PUBKEY=$PUBKEY|" "$ENV_FILE"
else
  echo "AGENT_SSH_PUBKEY=$PUBKEY" >> "$ENV_FILE"
fi

# --- Configuracion de los tres entornos de despliegue ----------------------------------------
# El pipeline despliega con `docker compose --env-file`, y ese fichero lleva la contrasena de
# la base de datos y la clave de firma de los JWT de cada entorno. Llega a Jenkins como una
# credencial de tipo FICHERO, no como texto: asi `withCredentials` lo escribe en una ruta
# temporal, lo enmascara en la traza y lo borra al terminar la etapa.
#
# JCasC declara esas credenciales con `secretBytes`, que espera base64. De ahi este paso: se
# codifica cada fichero de entorno y el resultado se entrega como un secreto mas.
#
# Consecuencia que conviene tener presente: si se edita un fichero de entorno, hay que volver
# a ejecutar este script Y recrear el controlador. El contenido viaja en el secreto, no por
# referencia.
ENTORNOS_DIR="$(cd "$JENKINS_DIR/../environments" && pwd)"
CAMBIO_ALGUNO=0
for entorno in development staging production; do
  origen="$ENTORNOS_DIR/$entorno.env"
  destino="$SECRETS_DIR/entorno_${entorno}_b64"
  if [[ -s "$origen" ]]; then
    nuevo="$(base64 -w0 < "$origen")"
    anterior="$(cat "$destino" 2>/dev/null || true)"
    if [[ "$nuevo" != "$anterior" ]]; then
      printf '%s' "$nuevo" > "$destino"
      chmod 600 "$destino"
      # Se avisa de que HABIA deriva, no solo de que se ha escrito. La diferencia importa: el
      # fichero de entorno se edita en el disco y el secreto es una copia, asi que entre editar
      # y reejecutar esto Jenkins sigue desplegando con la configuracion vieja. Es un fallo que
      # ya ocurrio --preproduccion se desplego sin su buzon de correo porque el secreto no se
      # habia regenerado-- y que el pipeline NO puede detectar: los ficheros de entorno estan
      # en .gitignore, no llegan al agente, y no hay nada con lo que comparar.
      echo "  ACTUALIZADO  $entorno.env habia cambiado desde la ultima vez."
      CAMBIO_ALGUNO=1
    fi
  else
    # Se crea vacio para que el compose no falle al montarlo; JCasC declarara la credencial
    # con contenido vacio y el despliegue de ese entorno fallara de forma visible.
    : > "$destino"
    chmod 600 "$destino"
    echo "  AVISO  falta ci/environments/$entorno.env; la credencial quedara vacia."
  fi
done

if (( CAMBIO_ALGUNO )); then
  cat <<'FIN'

  La configuracion de algun entorno ha cambiado. Jenkins la leyo al arrancar, asi que hay que
  recargarla o seguira desplegando con la anterior:

    curl -su admin:<contrasena> -X POST http://localhost:8090/configuration-as-code/reload

FIN
fi

# --- Secretos que hay que pegar a mano -------------------------------------------------------
FALTAN=0
crear_si_falta() {
  local fichero="$SECRETS_DIR/$1" ; local descripcion="$2"
  if [[ ! -s "$fichero" ]]; then
    : > "$fichero"
    chmod 600 "$fichero"
    echo "  FALTA  ci/jenkins/secrets/$1  — $descripcion"
    FALTAN=1
  fi
}

echo
echo "Secretos:"
crear_si_falta jenkins_admin_password "contraseña del administrador de Jenkins (invéntala)"
crear_si_falta github_token           "token fine-grained de GitHub: Metadata R, Contents R, Pull requests R, Commit statuses RW"
crear_si_falta sonarqube_token        "token de análisis del proyecto flowboard en SonarQube"

# El fichero de la clave privada debe terminar en salto de línea o OpenSSH lo rechaza.
[[ -s "$KEY" ]] && tail -c1 "$KEY" | read -r _ || echo >> "$KEY"

if (( FALTAN )); then
  echo
  echo "Rellena los ficheros marcados y vuelve a ejecutar este script para comprobarlo."
  echo "Cada uno lleva SOLO el valor, sin comillas y sin nombre de variable."
  exit 1
fi

echo "  todo listo."
echo
echo "Levanta el servidor con:"
echo "  docker compose -f ci/jenkins/compose.yaml --env-file ci/jenkins/jenkins.env up -d --build"

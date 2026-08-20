#!/usr/bin/env bash
# Arranca FlowBoard en modo desarrollo: la API en el puerto 8080 y el servidor de Vite en el 5173.
# Requiere PostgreSQL escuchando en el 5432 (docker compose up -d db).
# Vite proxea /api al backend, de modo que el frontend usa rutas relativas igual que en producción.
#
# Para probar el artefacto único (backend sirviendo la SPA compilada) usa en su lugar:
#   ./mvnw clean package && java -jar api/target/flow-board-0.0.1-SNAPSHOT.jar
set -euo pipefail

cd "$(dirname "$0")"

if [ ! -f development.env ]; then
  echo "Falta el fichero development.env en la raíz del repositorio." >&2
  echo "Cópialo de development.env.example y rellena JWT_SECRET_KEY y MAIL_PASSWORD." >&2
  exit 1
fi

# La API arranca con ddl-auto: validate y Flyway, asi que necesita PostgreSQL en marcha.
if ! (exec 3<>/dev/tcp/localhost/5432) 2>/dev/null; then
  echo "No hay nada escuchando en el puerto 5432." >&2
  echo "Levanta la base de datos con:  docker compose up -d db" >&2
  exit 1
fi

# Libera los puertos por si quedó algo de una ejecución anterior.
fuser -k 8080/tcp 2>/dev/null || true
fuser -k 5173/tcp 2>/dev/null || true

cleanup() {
  echo ""
  echo "Parando FlowBoard..."
  [ -n "${API_PID:-}" ] && kill "$API_PID" 2>/dev/null || true
  [ -n "${WEB_PID:-}" ] && kill "$WEB_PID" 2>/dev/null || true
}
trap cleanup EXIT INT TERM

echo "==> Arrancando la API en http://localhost:8080"
./mvnw -pl api -am spring-boot:run -Dfrontend.skip=true &
API_PID=$!

echo "==> Esperando a que la API responda..."
until curl -sf -o /dev/null http://localhost:8080/v3/api-docs; do
  if ! kill -0 "$API_PID" 2>/dev/null; then
    echo "La API ha terminado inesperadamente." >&2
    exit 1
  fi
  sleep 2
done
echo "==> API lista."

if [ ! -d frontend/node_modules ]; then
  echo "==> Instalando dependencias del frontend..."
  (cd frontend && npm ci --no-audit --no-fund)
fi

echo "==> Arrancando el frontend en http://localhost:5173"
(cd frontend && npm run dev) &
WEB_PID=$!

wait "$WEB_PID"

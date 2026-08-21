# =====================================================================================
# FlowBoard - imagen unica con API + interfaz web
#
# Coherente con el enfoque monolitico: el frontend se compila durante la construccion y
# sus recursos estaticos viajan dentro del artefacto del backend, que los sirve. El
# resultado es un solo contenedor con toda la funcionalidad.
# =====================================================================================

# --- Etapa de construccion -----------------------------------------------------------
FROM eclipse-temurin:25-jdk AS build

WORKDIR /build

# Primero solo lo que define las dependencias: mientras estos ficheros no cambien, Docker
# reutiliza la capa con el repositorio Maven y el node_modules ya descargados.
COPY mvnw ./
COPY .mvn/ .mvn/
COPY pom.xml ./
COPY api/pom.xml api/
COPY frontend/pom.xml frontend/
COPY frontend/package.json frontend/package-lock.json frontend/

RUN chmod +x mvnw && ./mvnw -B -q dependency:go-offline -DskipTests || true

# Ahora el codigo fuente, que cambia en cada commit.
COPY api/src/ api/src/
COPY frontend/ frontend/

# `package` construye la SPA con Vite y la empaqueta dentro del JAR ejecutable.
# Nunca usar -Dfrontend.skip=true aqui: el artefacto quedaria sin interfaz.
RUN ./mvnw -B clean package -DskipTests

# El JAR lleva version en el nombre; se normaliza para que la etapa siguiente no dependa de ella.
RUN cp api/target/flow-board-*.jar /build/app.jar

# --- Etapa de ejecucion ---------------------------------------------------------------
#
# ATENCION: esta etapa esta duplicada en `ci/Dockerfile.artefacto`, que es el que usa el
# pipeline para empaquetar el JAR ya verificado sin recompilarlo. Cualquier cambio de aqui
# --imagen base, usuario, HEALTHCHECK, opciones de la JVM-- hay que hacerlo tambien alli, o
# la imagen que se despliega dejara de ser equivalente a la que se construye en local.
FROM eclipse-temurin:25-jre AS runtime

# curl es necesario para el HEALTHCHECK.
RUN apt-get update \
 && apt-get install --no-install-recommends -y curl \
 && rm -rf /var/lib/apt/lists/*

# Usuario sin privilegios: un proceso que no necesita ser root no debe serlo.
RUN groupadd --system flowboard && useradd --system --gid flowboard --create-home flowboard

WORKDIR /app
COPY --from=build --chown=flowboard:flowboard /build/app.jar /app/app.jar

USER flowboard

EXPOSE 8080

# El estado agregado incluye la conexion con la base de datos: una aplicacion que arranca
# pero no alcanza sus datos esta fuera de servicio aunque su proceso siga vivo.
HEALTHCHECK --interval=15s --timeout=5s --start-period=60s --retries=5 \
    CMD curl -fsS http://localhost:8080/actuator/health || exit 1

ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]

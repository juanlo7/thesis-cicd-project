FROM eclipse-temurin:25-jdk AS build

WORKDIR /build

# Primero lo que define las dependencias, para que Docker reutilice la capa con Maven y node_modules
COPY mvnw ./
COPY .mvn/ .mvn/
COPY pom.xml ./
COPY api/pom.xml api/
COPY frontend/pom.xml frontend/
COPY frontend/package.json frontend/package-lock.json frontend/

RUN chmod +x mvnw && ./mvnw -B -q dependency:go-offline -DskipTests || true

COPY api/src/ api/src/
COPY frontend/ frontend/

# Nunca con -Dfrontend.skip=true: el artefacto quedaria sin interfaz
RUN ./mvnw -B clean package -DskipTests

RUN cp api/target/flow-board-*.jar /build/app.jar

# Esta etapa esta duplicada en `ci/Dockerfile.artefacto`: cualquier cambio va alli tambien
FROM eclipse-temurin:25-jre AS runtime

RUN apt-get update \
 && apt-get install --no-install-recommends -y curl \
 && rm -rf /var/lib/apt/lists/*

RUN groupadd --system flowboard && useradd --system --gid flowboard --create-home flowboard

WORKDIR /app
COPY --from=build --chown=flowboard:flowboard /build/app.jar /app/app.jar

USER flowboard

EXPOSE 8080

HEALTHCHECK --interval=15s --timeout=5s --start-period=60s --retries=5 \
    CMD curl -fsS http://localhost:8080/actuator/health || exit 1

ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]

# La base aporta el servidor SSH y el tiempo de ejecucion del proceso agente; el JDK completo
# y el cliente de Docker se anaden abajo.
FROM jenkins/ssh-agent:8.9.0-jdk25

ARG DOCKER_CLI_VERSION=29.4.3
ARG DOCKER_COMPOSE_VERSION=v5.1.3

# La imagen base no trae un JDK completo pese a llamarse `-jdk25`, sino un tiempo de ejecucion
# recortado con jlink sin `javac` ni `java.naming`, con lo que `./mvnw verify` muere con un
# NoClassDefFoundError que no menciona el motivo. Se sustituye por Temurin en la misma version
# exacta y en la misma ruta, para que el punto de entrada y las sesiones SSH no cambien
COPY --from=eclipse-temurin:25.0.3_9-jdk /opt/java/openjdk /opt/java/openjdk

# El del anfitrion (`getent group docker | cut -d: -f3`): el socket pertenece a ese grupo por
# numero, y si no coincide el agente recibe "permission denied" al primer comando
ARG DOCKER_GID=984

USER root

RUN apt-get update \
 && apt-get install --no-install-recommends -y curl ca-certificates \
 && rm -rf /var/lib/apt/lists/*

# Solo el cliente, nunca el demonio. El binario estatico oficial en lugar del repositorio apt:
# asi la version queda fijada y no depende del nombre en clave de la distribucion base
RUN curl -fsSL "https://download.docker.com/linux/static/stable/x86_64/docker-${DOCKER_CLI_VERSION}.tgz" -o /tmp/docker.tgz \
 && tar -xzf /tmp/docker.tgz -C /tmp --strip-components=1 docker/docker \
 && install -m 0755 /tmp/docker /usr/local/bin/docker \
 && rm -f /tmp/docker.tgz /tmp/docker

# Compose como plugin, para que `docker compose` funcione tal cual aparece en ci/
RUN mkdir -p /usr/local/lib/docker/cli-plugins \
 && curl -fsSL "https://github.com/docker/compose/releases/download/${DOCKER_COMPOSE_VERSION}/docker-compose-linux-x86_64" \
      -o /usr/local/lib/docker/cli-plugins/docker-compose \
 && chmod 0755 /usr/local/lib/docker/cli-plugins/docker-compose

# El usuario `jenkins` entra en el grupo del socket; si el GID ya existe con otro nombre, se
# reutiliza ese grupo
RUN if getent group "${DOCKER_GID}" >/dev/null 2>&1; then \
      usermod -aG "$(getent group "${DOCKER_GID}" | cut -d: -f1)" jenkins; \
    else \
      groupadd --gid "${DOCKER_GID}" docker && usermod -aG docker jenkins; \
    fi

# Tienen que existir y pertenecer a `jenkins` antes de que Docker cree los volumenes: sobre una
# ruta inexistente el volumen se crea vacio y de root, y Maven no podria escribir en su
# repositorio local. Node no se instala: lo descarga frontend-maven-plugin, y asi lo fija el POM
RUN mkdir -p /home/jenkins/agent /home/jenkins/.m2 \
 && chown -R jenkins:jenkins /home/jenkins

# Se conserva el USER root de la base: el punto de entrada arranca sshd. La sesion SSH entra
# como `jenkins` y hereda sus grupos, incluido el de Docker.

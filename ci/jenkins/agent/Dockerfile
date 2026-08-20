# =====================================================================================
# Agente de construccion.
#
# §4.1 valora que cada etapa del proceso se configure de forma explicita; separar el
# controlador del agente es la primera de esas separaciones y la que recomienda la propia
# documentacion de Jenkins: el controlador coordina, el agente ejecuta. Aqui esa separacion
# es real, no nominal: el controlador arranca con cero ejecutores.
#
# La base aporta el servidor SSH y el tiempo de ejecucion del proceso agente. El resto --el
# JDK de verdad, el cliente de Docker-- se anade abajo.
# =====================================================================================
FROM jenkins/ssh-agent:8.9.0-jdk25

# Todas las versiones fijadas, por el mismo motivo que en plugins.txt.
ARG DOCKER_CLI_VERSION=29.4.3
ARG DOCKER_COMPOSE_VERSION=v5.1.3

# -------------------------------------------------------------------------------------
# EL JDK COMPLETO, que la imagen base NO trae pese a llamarse `-jdk25`.
#
# Lo que trae es un tiempo de ejecucion recortado con jlink: seis modulos y dos ejecutables
# (`java` y `keytool`). Sobra para lo que la imagen se propone --ejecutar el proceso agente
# de Jenkins-- y falta para todo lo demas. El sintoma es enganoso: `./mvnw -v` responde con
# normalidad y `./mvnw verify` muere con
#
#   Exception in thread "main" java.lang.NoClassDefFoundError: javax/naming/NamingException
#
# porque el modulo `java.naming` no esta en la imagen, y Maven lo necesita para resolver el
# POM padre. Tampoco hay `javac`, de modo que no se podria compilar nada.
#
# Se sustituye por el JDK de Temurin en la MISMA version exacta que el recortado (25.0.3+9) y
# en la misma ruta, para que ni el punto de entrada ni las sesiones SSH tengan que cambiar
# nada. Copiar la carpeta desde otra imagen, en lugar de instalar por apt, mantiene la version
# fijada y no depende del nombre en clave de la distribucion.
# -------------------------------------------------------------------------------------
COPY --from=eclipse-temurin:25.0.3_9-jdk /opt/java/openjdk /opt/java/openjdk

# GID del grupo `docker` DEL ANFITRION. Debe coincidir exactamente con el de la maquina
# (`getent group docker | cut -d: -f3`): el socket montado pertenece a ese grupo por numero,
# no por nombre, y si no coincide el agente recibe "permission denied" al primer comando.
ARG DOCKER_GID=984

USER root

# curl no viene en la imagen base y se necesita tanto aqui como en las etapas del pipeline
# (la verificacion posterior al despliegue de §3.5 es una consulta al health check).
RUN apt-get update \
 && apt-get install --no-install-recommends -y curl ca-certificates \
 && rm -rf /var/lib/apt/lists/*

# Solo el CLIENTE de Docker, nunca el demonio: el agente no ejecuta contenedores, se los pide
# al demonio del anfitrion a traves del socket montado (Docker-outside-of-Docker). Se instala
# el binario estatico oficial en lugar de anadir el repositorio apt de Docker, porque asi la
# version queda fijada de forma exacta y la construccion no depende del nombre en clave de la
# distribucion base.
RUN curl -fsSL "https://download.docker.com/linux/static/stable/x86_64/docker-${DOCKER_CLI_VERSION}.tgz" -o /tmp/docker.tgz \
 && tar -xzf /tmp/docker.tgz -C /tmp --strip-components=1 docker/docker \
 && install -m 0755 /tmp/docker /usr/local/bin/docker \
 && rm -f /tmp/docker.tgz /tmp/docker

# Compose como plugin del cliente, para que `docker compose` funcione tal cual aparece en los
# ficheros de ci/ y en la documentacion del proyecto.
RUN mkdir -p /usr/local/lib/docker/cli-plugins \
 && curl -fsSL "https://github.com/docker/compose/releases/download/${DOCKER_COMPOSE_VERSION}/docker-compose-linux-x86_64" \
      -o /usr/local/lib/docker/cli-plugins/docker-compose \
 && chmod 0755 /usr/local/lib/docker/cli-plugins/docker-compose

# El usuario `jenkins` entra en el grupo del socket. La alternativa --ejecutar el agente como
# root-- se descarta: ya se rechazo en el Dockerfile de la aplicacion y seria incoherente
# admitirla aqui. Si el GID ya existe en la imagen con otro nombre, se reutiliza ese grupo.
RUN if getent group "${DOCKER_GID}" >/dev/null 2>&1; then \
      usermod -aG "$(getent group "${DOCKER_GID}" | cut -d: -f1)" jenkins; \
    else \
      groupadd --gid "${DOCKER_GID}" docker && usermod -aG docker jenkins; \
    fi

# Los directorios tienen que existir Y pertenecer a `jenkins` ANTES de que Docker cree los
# volumenes con nombre: un volumen sobre una ruta inexistente se crea vacio y propiedad de
# root, y Maven no podria escribir en su repositorio local.
#
# Node no se instala a proposito: `frontend-maven-plugin` descarga su propio Node y su propio
# npm durante la construccion, de modo que la version usada la fija el POM y no la imagen.
RUN mkdir -p /home/jenkins/agent /home/jenkins/.m2 \
 && chown -R jenkins:jenkins /home/jenkins

# Se conserva el USER root de la imagen base: el punto de entrada arranca sshd, que necesita
# privilegios. La sesion SSH entra como `jenkins` y hereda sus grupos, incluido el de Docker.

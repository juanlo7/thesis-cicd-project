# FlowBoard

Tablero de tareas al estilo Trello: API REST en Spring Boot que sirve ademas su propia interfaz
web en React, empaquetadas en un unico artefacto ejecutable. Es el banco de pruebas de un TFG
sobre integracion y despliegue continuos con Jenkins y Docker.

```bash
./mvnw clean package                                  # un solo JAR con API e interfaz
docker compose --env-file development.env up -d       # aplicacion y PostgreSQL en local
./run.sh                                              # modo desarrollo: API en 8080, Vite en 5173
```

El proceso de integracion y despliegue esta en el [`Jenkinsfile`](Jenkinsfile) y en
[`ci/`](ci/README.md).

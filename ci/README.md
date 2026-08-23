# Infraestructura del pipeline

Todo lo que define el proceso de integración y despliegue vive aquí, versionado junto a la
aplicación. Es una exigencia de §1.1 del diseño: *el proceso se define como código y se
versiona junto con la aplicación, de modo que el propio flujo de despliegue evoluciona con
el proyecto y queda sujeto al mismo control de cambios*.

```
ci/
├── jenkins/               servidor de integración continua: controlador y agente (§4.3)
├── sonarqube/             servidor de análisis estático (§2.2)
├── registry/              registro local de imágenes (§1.4)
├── environments/          los tres entornos de despliegue (§3.2)
├── Dockerfile.artefacto   empaqueta el JAR ya verificado, sin recompilarlo (§3.1)
├── analyze.sh             análisis estático, en local y desde el pipeline (§2.2)
├── desplegar.sh           despliegue y comprobación de salud (§3.3, §3.5)
├── pruebas-de-sistema.sh  Playwright contra el entorno desplegado (§2.7)
├── pruebas-de-carga.sh    k6 contra el entorno desplegado (§2.8)
├── Jenkinsfile.revertir   job de reversión (§3.5)
├── Jenkinsfile.mutacion   job programado de mutación (§2.6)
└── Jenkinsfile.carga      job programado de carga (§2.8)
```

Los dos scripts los usan por igual una persona y el pipeline, y eso es deliberado: si hubiera
dos implementaciones, la que se usa para diagnosticar un problema acabaría dejando de
reproducir la que lo provocó.

Las **etapas** del pipeline no están aquí, sino en el [`Jenkinsfile`](../Jenkinsfile) de la raíz:
viajan con la rama, de modo que un cambio en el proceso se revisa igual que un cambio en el
código. `ci/jenkins/` es el servidor que las ejecuta.

Los ficheros `*.env` con credenciales **no** se versionan; se versionan sus plantillas
`*.env.example`. Cópialas y rellénalas antes de levantar nada.

> `ci/` queda **dentro** del análisis de SonarQube, a propósito: sus sensores de Dockerfile,
> de infraestructura como código y de secretos comprueban la definición del pipeline con el
> mismo rasero que la aplicación.

---

## Puertos

| Puerto | Qué |
|---|---|
| 5000 | Registro de imágenes |
| 8080 | Bucle de trabajo local (`compose.yaml` de la raíz, `./run.sh`) |
| 8081 | Entorno de **desarrollo** |
| 8082 | Entorno de **preproducción** |
| 8083 | Entorno de **producción** |
| 8025 | Buzón de pruebas de **preproducción** |
| 8090 | Jenkins |
| 9000 | SonarQube |

El 8025 es la interfaz y la API de Mailpit, el servidor de correo de pruebas que solo lleva
preproducción. Su puerto SMTP (1025) **no** se publica: quien lo usa es la aplicación, por la red
interna de Compose. Existe porque el registro manda un código por correo, y sin él las pruebas de
sistema no podrían pasar de la pantalla de acceso.

Los contenedores de PostgreSQL de los tres entornos **no publican** su puerto: la
aplicación los alcanza por la red interna de Compose. El del bucle local sí lo publica
(5432), porque ahí la base de datos se inspecciona a mano.

El agente de Jenkins tampoco publica ninguno: el controlador lo alcanza por SSH a través de la
red interna de Compose. Y el puerto 50000, el de los agentes entrantes, no se abre porque aquí
no hay ninguno.

---

## Puesta en marcha

```bash
# 1. Análisis estático
cp ci/sonarqube/sonarqube.env.example ci/sonarqube/sonarqube.env
docker compose -f ci/sonarqube/compose.yaml --env-file ci/sonarqube/sonarqube.env up -d
curl -s http://localhost:9000/api/system/status          # "status":"UP"

# 2. Registro de imágenes
docker compose -f ci/registry/compose.yaml up -d
curl -s http://localhost:5000/v2/_catalog

# 3. Configuración de cada entorno (secretos DISTINTOS en cada uno).
#    ANTES del paso 4: init-secrets.sh los codifica para entregárselos a Jenkins.
for e in development staging production; do
  cp ci/environments/$e.env.example ci/environments/$e.env    # y edítalo
done

# 4. Servidor de integración continua
./ci/jenkins/init-secrets.sh     # genera la clave del agente y avisa de lo que falta rellenar
docker compose -f ci/jenkins/compose.yaml --env-file ci/jenkins/jenkins.env up -d --build
curl -sf -o /dev/null http://localhost:8090/login && echo "Jenkins arriba"
```

`init-secrets.sh` es idempotente y hace cuatro cosas: crea `jenkins.env` a partir de la plantilla,
lee el GID real del grupo `docker` de la máquina —el agente lo necesita para poder usar el socket
montado—, genera el par de claves con el que el controlador lanza el agente, y **codifica en
base64 los tres ficheros de entorno** para que JCasC pueda declararlos como credenciales de tipo
fichero. Deja preparados, y vacíos, los tres secretos que hay que rellenar a mano: la contraseña
del administrador, el token *fine-grained* de GitHub y el token de análisis de SonarQube.

> **El paso 3 va antes que el paso 4, y no es casual.** `init-secrets.sh` codifica los ficheros
> de entorno; si no existen, las credenciales quedan vacías. Si más adelante editas un
> `ci/environments/*.env`, vuelve a ejecutar el script y **recarga la configuración**:
>
> ```bash
> ./ci/jenkins/init-secrets.sh
> curl -su admin:<contrasena> -X POST http://localhost:8090/configuration-as-code/reload
> ```
>
> Basta con recargar, y conviene entender por qué, porque no es lo mismo que con `jenkins.env`.
> Compose entrega los secretos como **bind mounts**, así que el contenido que ve el contenedor
> cambia en cuanto cambia el fichero; lo único que sigue desactualizado es lo que JCasC leyó al
> arrancar, y eso lo arregla la recarga. Las variables de `jenkins.env`, en cambio, se fijan al
> **crear** el contenedor y ahí sí hay que recrearlo.

Todo el servidor está definido en [`ci/jenkins/casc/jenkins.yaml`](jenkins/casc/jenkins.yaml), que
se monta en **solo lectura**: lo que se toque por la interfaz no sobrevive a un reinicio. Para
cambiar la configuración se edita ese fichero y se recarga:

```bash
# Cambio solo en jenkins.yaml: basta con recargar
curl -su admin:<contrasena> -X POST http://localhost:8090/configuration-as-code/reload

# Cambio en jenkins.env: hay que RECREAR el contenedor, no reiniciarlo.
# Las variables de entorno se fijan al crearlo, y la recarga no las ve.
docker compose -f ci/jenkins/compose.yaml --env-file ci/jenkins/jenkins.env up -d controller
```

### Lo que no automatiza nada, y por qué

> **El aviso de SonarQube a Jenkins.** La puerta de calidad espera a que SonarQube avise cuando
> termina de procesar un análisis. Se configura una vez en *Administration → Configuration →
> Webhooks*, apuntando a `http://host.docker.internal:8090/sonarqube-webhook/` —con la barra
> final, y con ese nombre y no `localhost`, porque quien llama es el contenedor de SonarQube—.
> La API de webhooks exige credenciales de administrador, que no se guardan en ningún sitio.

> **Las reglas de protección de rama.** En GitHub, *Settings → Rules → Rulesets*, y son **dos**,
> porque `development` y las ramas de promoción se protegen de cosas distintas. Ninguna la aplica
> el pipeline, y es a propósito: el token del servidor no tiene permiso de administración, porque
> el servidor vigilado no debe poder modificar su propia vigilancia. **Sin excepciones en ninguna
> de las dos**: un *bypass* para el propietario dejaría fusionar en rojo y vaciaría de sentido el
> experimento que las justifica.
>
> `verificacion-obligatoria`, sobre **`development`**: petición de fusión obligatoria (0
> aprobaciones), el *check* `continuous-integration/jenkins/pr-merge` en verde, rama al día, y ni
> borrado ni reescritura. Ese *check* y no el de las ramas: cuando una rama tiene una petición de
> fusión abierta, Jenkins deja de construirla y construye **la fusión**, que publica un contexto
> distinto. Exigir el de rama produce una puerta que no puede satisfacerse nunca, y desde fuera
> eso se ve igual que una puerta que funciona.
>
> `promocion-verificada`, sobre **`staging`** y **`production`**: el *check*
> `continuous-integration/jenkins/branch` en verde —aquí sí el de rama: no hay petición de fusión,
> se promociona con un empuje en avance rápido—, sin *strict*, y ni borrado ni reescritura. **Sin**
> exigir petición de fusión.
>
> El efecto de esta segunda regla es el que interesa: lo único que puede empujarse a `staging` o
> `production` es un commit que Jenkins ya construyó en verde. Un commit de fusión, por ser nuevo,
> no tiene estado y GitHub lo rechaza. Nótese que no es *Block force pushes* lo que lo impide
> —empujar un commit de fusión sobre `staging` sería un avance rápido perfectamente válido—, sino
> la ausencia de estado verde.

## Analizar

```bash
cp ci/sonarqube/analysis-token.env.example ci/sonarqube/analysis-token.env   # y pega el token
./ci/analyze.sh                  # construye, prueba y analiza
./ci/analyze.sh --skip-build     # solo el escáner, sobre los informes ya presentes en target/
```

La segunda forma es la que usa el pipeline: las pruebas ya se han ejecutado en sus propias
etapas, así que repetirlas aquí duplicaría el trabajo y, peor aún, haría que el análisis
midiese una ejecución distinta de la verificada.

El script **fija la versión del escáner** y lo invoca con coordenadas completas. `mvn sonar:sonar`
a secas no sirve: resuelve el plugin por prefijo, lo que exige declarar
`org.sonarsource.scanner.maven` en los `pluginGroups` del `settings.xml` de cada máquina —si no,
falla con `No plugin found for prefix 'sonar'`— y además descargaría la última versión disponible
en cada ejecución. La etapa de análisis del `Jenkinsfile` llama a este mismo script, de modo que
analizar en local y analizar en el pipeline son literalmente lo mismo.

## Desplegar y promocionar

Ya no se hace a mano: lo hace el pipeline. Lo que sigue describe qué ocurre y cómo intervenir.

**El artefacto nace una sola vez**, al integrar en `development`, etiquetado con el commit. La
imagen **no recompila la aplicación**: empaqueta el JAR que las etapas anteriores construyeron,
probaron y analizaron (`ci/Dockerfile.artefacto`). Si recompilase, lo desplegado sería un segundo
binario distinto del verificado.

**Promocionar es un avance rápido**, y nada más:

```bash
git fetch origin
git push origin origin/development:refs/heads/staging      # y, cuando toque, staging -> production
```

> **Nombra el origen explícitamente.** `git push origin development:staging` empuja tu rama
> **local**, y con un clon desactualizado promociona una versión antigua sin que nada avise. La
> puerta tampoco avisa, y no por un fallo suyo: ese commit fue construido y está en verde, así que
> cumple la regla. Garantiza que lo que promocionas **ha sido verificado**, no que sea **lo
> último**.

Jenkins descubre la rama, **se salta las etapas de verificación** —ese commit ya se verificó
entero en `development`— y despliega la misma imagen. De ahí que promocionar cueste segundos.

La etiqueta a desplegar no se transporta entre ejecuciones: cada rama la calcula con
`git rev-parse --short HEAD`. Como el commit promocionado es literalmente el mismo, la etiqueta
coincide sin necesidad de guardar estado en ninguna parte.

> **Por qué el avance rápido y no una petición de fusión.** GitHub no sabe fusionar en avance
> rápido desde su interfaz: siempre crea un commit nuevo. Y un commit nuevo nunca se ha
> construido, así que no tiene estado de verificación. Como la regla sobre `staging` y
> `production` exige ese estado en verde, **lo único que puede empujarse a esas ramas es un
> commit que Jenkins ya construyó**. «Promocionar y no reconstruir» deja de ser una convención
> que hay que recordar y pasa a imponerlo la propia puerta.

Para desplegar sin pasar por el servidor —depurar, o una máquina sin Jenkins— está el mismo
script que usa el pipeline:

```bash
ci/desplegar.sh development 7d8359e ci/environments/development.env
```

Comprueba que la imagen existe en el registro, despliega recreando solo el contenedor de la
aplicación —el de la base de datos sigue en marcha, con sus datos en el volumen (§3.3)— y espera
a que `/actuator/health` responda `UP`. Exige `"status":"UP"` y no un 200 cualquiera: el estado
agregado incluye la base de datos, y una aplicación arrancada que no alcanza sus datos está
fuera de servicio aunque su proceso siga vivo.

> Desde dentro de un contenedor hay que pasarle `ANFITRION_DESPLIEGUE=host.docker.internal`.
> Afecta a `curl`, no a `docker`: las órdenes de Docker las ejecuta el demonio del anfitrión, que
> resuelve `localhost` correctamente.

## Pruebas de sistema

Ejercitan la aplicación **ya desplegada**, a través de la red y con su base de datos real. Las
ejecuta el pipeline al promocionar a preproducción, y se pueden lanzar igual a mano:

```bash
ci/pruebas-de-sistema.sh staging
```

Corren dentro de la **imagen oficial de Playwright**, como contenedor hermano, y no con navegadores
instalados en el agente. Dos motivos: la etiqueta de la imagen fija la versión de los navegadores
—coherente con fijar todas las demás versiones del montaje—, y evita depender de que
`playwright install --with-deps` reconozca la distribución del agente, que es Debian 13.

> La etiqueta de la imagen y `@playwright/test` en `e2e/package.json` tienen que ir a la par. Por
> eso la dependencia está fijada exacta, sin `^`: ya se habían separado una vez.

**Lo que su fallo provoca, y es lo importante.** Los builds de `development` y de `staging`
publican el estado del **mismo commit** con el **mismo contexto**. Si las pruebas de sistema fallan,
ese commit pasa a rojo y la regla de `production` —que exige ese contexto en verde— **rechaza el
empuje**. Un fallo funcional detectado en preproducción impide publicar sin que nadie tenga que
acordarse de mirarlo.

Cuando algo falla, el build archiva los rastros, las capturas y los vídeos que Playwright conserva
—solo de lo que falla, nunca de lo que pasa—, de modo que se diagnostica sin reproducirlo.

## Verificaciones programadas

Dos jobs que **no** son etapas del pipeline, y la diferencia importa:

> Una etapa **bloquea**: su fallo impide que el commit avance. Un job programado **informa**: cuando
> se ejecuta ya no hay nada que detener. Responden a preguntas distintas — «¿puede publicarse
> esto?» frente a «¿se está degradando algo?».

| Job | Qué mide | Cuándo |
|---|---|---|
| **Pruebas de mutación** | Si la batería del dominio detectaría de verdad un error (§2.6) | De madrugada, `H H(2-4)` |
| **Pruebas de carga** | El rendimiento de preproducción sobre un recorrido que consulta datos (§2.8) | Después, `H H(5-6)` |

Los horarios no se solapan a propósito: medir el rendimiento mientras PIT satura los núcleos no
mediría el rendimiento de la aplicación.

> **Un límite del entorno, dicho claro.** Esto corre en un portátil que no siempre está encendido y
> Jenkins no recupera las ejecuciones perdidas. El disparador programado es el mecanismo correcto y
> queda declarado, pero en la práctica ambos jobs se lanzan también a mano. Su utilidad real depende
> de que la máquina esté disponible, que es una condición del entorno de validación y no del
> procedimiento.

**Los dos umbrales están medidos, no inventados**, y eso los hace útiles:

- Mutación: la medición actual da 343 mutantes, 232 detectados (**68 %**), 90 sin cobertura y una
  fuerza de las pruebas del **92 %**. Los umbrales quedan en 65 y 88. Vigilan cosas distintas: el
  primero la **amplitud** —baja al añadir dominio sin probar—, el segundo la **profundidad** —baja
  cuando una prueba recorre código sin comprobar su resultado—.

  > La medición anterior, antes de que el dominio tuviera pruebas propias, era 27 % y 73 %. Lo que
  > movió la cifra no fue perseguir cobertura, sino comprobar lo que ya se ejecutaba: nueve de los
  > mutantes que sobrevivían consistían en borrar el registro de un evento de dominio.
- Carga: la medición dio **p(95) = 5,2 ms**. El umbral heredado era 500 ms y no habría detectado
  nada; queda en 50 ms.

## Revertir

La imagen anterior sigue en el registro, etiquetada con su commit (§3.5). Revertir es volver a
desplegarla; no se reconstruye nada.

Desde Jenkins, en el job **Revertir un entorno**: se elige entorno y etiqueta. La primera vez hay
que lanzarlo una vez para que aparezca el formulario —Jenkins no conoce los parámetros de un
pipeline declarativo hasta haberlo ejecutado—, y esa primera ejecución falla a propósito pidiendo
la etiqueta.

A mano, si el servidor no está disponible:

```bash
curl -s http://localhost:5000/v2/flowboard/tags/list        # etiquetas disponibles
ci/desplegar.sh production <etiqueta-anterior> ci/environments/production.env
```

> **La base de datos no se revierte.** Las migraciones de Flyway ya aplicadas siguen aplicadas.
> Volver a una imagen anterior funciona mientras su modelo siga siendo compatible con el esquema
> actual, que es el caso de una migración aditiva. Por eso §3.4 obliga a **añadir** ficheros de
> migración y nunca a editar uno ya aplicado.

> **Revertir compra tiempo, no arregla nada.** La rama sigue apuntando a la versión defectuosa, y
> la próxima ejecución del pipeline sobre ella volvería a desplegarla.

## Operación

```bash
# Estado de un entorno
docker compose -f ci/environments/compose.<entorno>.yaml \
               --env-file ci/environments/<entorno>.env ps

# Registros de la aplicación
docker compose -f ci/environments/compose.<entorno>.yaml \
               --env-file ci/environments/<entorno>.env logs -f app

# Parar sin perder datos
docker compose -f ci/environments/compose.<entorno>.yaml \
               --env-file ci/environments/<entorno>.env down

# Parar Y BORRAR los datos del entorno
docker compose ... down -v
```

> `--env-file` es obligatorio y va **antes** del subcomando: Compose solo carga
> automáticamente un fichero llamado `.env`.

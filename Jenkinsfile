// =====================================================================================
// Pipeline de FlowBoard.
//
// El fichero vive en la raiz del repositorio y no en la configuracion del servidor: §1.1
// exige que el proceso se defina como codigo y se versione junto con la aplicacion. La
// consecuencia practica es que cada rama lleva su propio proceso, de modo que un cambio en
// el pipeline se revisa en una peticion de fusion igual que un cambio en el codigo.
//
// El pipeline hace cosas distintas segun la rama, y por eso a partir de la etapa 2 casi
// todas llevan `when`:
//
//   - Rama de funcionalidad o peticion de fusion -> solo se verifica (etapas 2-6). No se
//     despliega nada, porque el codigo todavia no esta integrado.
//   - development -> se verifica, se EMPAQUETA la imagen, se publica en el registro y se
//     despliega en el entorno de desarrollo. Es el unico momento en que nace el artefacto.
//   - staging y production -> NO se verifica y NO se construye nada. Se comprueba que la
//     imagen de ese commit existe y se despliega. Lo que avanza entre entornos es siempre
//     la misma imagen (§1.4).
// =====================================================================================

pipeline {
    // El controlador arranca con cero ejecutores, asi que esta etiqueta no es decorativa:
    // sin un agente que la lleve, el pipeline no puede ejecutarse en ninguna parte.
    agent { label 'docker' }

    options {
        // Cada linea de traza con su hora. Es lo que permite decir cuanto cuesta cada etapa
        // y sostener con datos el orden por coste creciente de §1.2.
        timestamps()
        // Un build colgado --tipicamente esperando un contenedor que no arranca-- ocuparia
        // un ejecutor de forma indefinida.
        timeout(time: 30, unit: 'MINUTES')
        buildDiscarder(logRotator(numToKeepStr: '20'))
        // El pipeline hace su propio checkout en la etapa de preparacion.
        skipDefaultCheckout(true)
    }

    stages {

        stage('Preparar') {
            steps {
                checkout scm
                script {
                    // La etiqueta de la imagen es el COMMIT y no el numero de build. De ahi
                    // depende todo el mecanismo de promocion: como a staging y a production
                    // solo puede llegar --en avance rapido-- un commit ya construido, la
                    // etiqueta que calcula aqui una rama permanente coincide exactamente con
                    // la que calculo development. No hace falta transportar ningun dato entre
                    // builds ni consultar el historico: la identidad del artefacto ES la del
                    // commit. Un numero de build seria distinto en cada ejecucion y obligaria
                    // a llevar la cuenta en alguna parte.
                    env.COMMIT = sh(script: 'git rev-parse --short HEAD', returnStdout: true).trim()
                    env.IMAGEN = "localhost:5000/flowboard:${env.COMMIT}"

                    // Correspondencia entre rama permanente y entorno (§1.4). Vacio en las
                    // ramas de funcionalidad, que no despliegan.
                    def puertos = [development: '8081', staging: '8082', production: '8083']
                    env.ENTORNO = puertos.containsKey(env.BRANCH_NAME) ? env.BRANCH_NAME : ''
                    env.PUERTO  = puertos[env.BRANCH_NAME] ?: ''
                }
                echo "Rama ${env.BRANCH_NAME} - commit ${env.COMMIT}" +
                     (env.ENTORNO ? " - despliega en ${env.ENTORNO} (${env.PUERTO})" : " - solo verificacion")
                // Las versiones de las herramientas en la traza: cuando un build falla por el
                // entorno y no por el codigo, esta es la primera informacion que hace falta.
                sh '''
                    java -version
                    ./mvnw -v
                    docker version --format '{{.Client.Version}} / {{.Server.Version}}'
                '''
            }
        }

        // Se construye ANTES de probar y una sola vez. El artefacto que se prueba es
        // exactamente el que se analiza (§1.1: construir una vez, promocionar despues).
        stage('Construir') {
            when {
                // En staging y production NO se construye. El commit que llega a esas ramas es, por
                // construccion del mecanismo de promocion, el mismo que ya se construyo y verifico
                // entero en development: la regla de proteccion solo admite ahi commits que Jenkins
                // haya marcado en verde, y un commit de fusion --que seria nuevo-- no tiene estado y
                // GitHub lo rechaza. Repetir las etapas 2-6 volveria a medir exactamente lo mismo.
                // Es §1.1 llevado hasta el final: construir una vez, VERIFICAR una vez, promocionar
                // despues. Promocionar cuesta asi segundos, no minutos.
                not { anyOf { branch 'staging'; branch 'production' } }
            }
            steps {
                sh './mvnw -B clean package -DskipTests'
            }
        }

        // Primera tanda: dominio y arquitectura. Segundos, sin Docker, sin red. Aqui es donde
        // §1.2 quiere que fallen los errores tontos, antes de gastar nada.
        //
        // `-Dfrontend.skip=true` en esta etapa y en la siguiente: la interfaz ya se construyo
        // en la etapa anterior y el espacio de trabajo no se ha limpiado, asi que repetir la
        // compilacion de Vite solo anadiria minutos.
        stage('Pruebas unitarias y de arquitectura') {
            when {
                // Mismo motivo que la etapa anterior.
                not { anyOf { branch 'staging'; branch 'production' } }
            }
            steps {
                sh './mvnw -B test -Dfrontend.skip=true'
            }
        }

        // Segunda tanda: las que levantan un PostgreSQL real por Testcontainers y las de
        // comportamiento. Caras, y por eso van despues.
        stage('Pruebas de integracion') {
            when {
                // Mismo motivo.
                not { anyOf { branch 'staging'; branch 'production' } }
            }
            steps {
                sh './mvnw -B verify -Dskip.unit.tests=true -Dfrontend.skip=true'
            }
        }

        // =============================================================================
        // SonarQube es un recurso COMPARTIDO por todas las ramas, y conviene decirlo de forma
        // explicita en lugar de confiar en que no coincidan.
        //
        // Su edicion Community no analiza por rama: todas escriben en el MISMO proyecto. Dos
        // analisis simultaneos se rechazan con "Date of analysis cannot be older than the date
        // of the last known analysis on this project", y eso ocurrio en cuanto dos ramas se
        // construyeron a la vez en los dos ejecutores del agente.
        //
        // El cerrojo abarca el analisis Y la puerta, y no solo el analisis, porque la puerta
        // lee el resultado de ESE analisis: mantenerlo tomado hasta haberlo consultado evita
        // depender de como resuelva `waitForQualityGate` un proyecto que ha cambiado por debajo.
        //
        // Se prefiere a bajar el agente a un ejecutor, que era el otro arreglo posible. Aquel
        // serializaria todo el pipeline --pruebas incluidas-- para evitar un conflicto que solo
        // afecta a dos etapas, y ademas dejaria de proteger nada en cuanto hubiera un segundo
        // agente, porque el limite seria por agente y el recurso es global.
        // =============================================================================
        stage('Analisis y puerta de calidad') {
            when {
                not { anyOf { branch 'staging'; branch 'production' } }
            }
            options {
                lock(resource: 'sonarqube', inversePrecedence: true)
            }
            stages {
            // ---------------------------------------------------------------------------------
            // DESVIACION CONSCIENTE RESPECTO A §1.2, que situa el analisis estatico ANTES de las
            // pruebas.
            //
            // Aqui no puede ir ahi: el analisis consume el informe de cobertura de JaCoCo y los
            // informes de Surefire y Failsafe, que solo existen una vez ejecutadas las pruebas.
            // Lanzarlo antes significaria enviar a SonarQube un analisis sin cobertura y sin
            // resultados de prueba, es decir, vaciar de contenido la puerta de calidad definida
            // en el incremento anterior.
            //
            // El principio de §1.2 --coste creciente, detenerse cuanto antes-- se respeta donde
            // importa: la puerta sigue parando el proceso antes de construir ninguna imagen y
            // antes de desplegar nada. Lo que cambia es el orden relativo de dos etapas de
            // verificacion, no el criterio.
            // ---------------------------------------------------------------------------------
            stage('Analisis estatico') {
                when {
                    // Mismo motivo: el analisis de este commit ya esta en SonarQube.
                    not { anyOf { branch 'staging'; branch 'production' } }
                }
                steps {
                    // Inyecta la URL del servidor y el token de la credencial `sonarqube-token`,
                    // de forma que el script no necesita conocer ninguno de los dos.
                    withSonarQubeEnv('SonarQube local') {
                        // El mismo script que se usa en local, con la opcion que evita repetir la
                        // construccion y las pruebas ya hechas en las etapas anteriores.
                        sh 'SONAR_TOKEN="$SONAR_AUTH_TOKEN" ./ci/analyze.sh --skip-build'
                    }
                }
            }

            // La puerta no se consulta en bucle: SonarQube avisa a Jenkins por un webhook cuando
            // termina de procesar el analisis (configurado hacia host.docker.internal:8090). Es el
            // mecanismo previsto por la herramienta y no gasta ciclos esperando.
            stage('Puerta de calidad') {
                when {
                    // Mismo motivo: la puerta ya se atraveso cuando este commit paso por development.
                    not { anyOf { branch 'staging'; branch 'production' } }
                }
                steps {
                    // Tiempo de espera propio, mas corto que el del pipeline: si el webhook no
                    // llega, el fallo debe ser reconocible y no un build colgado media hora.
                    timeout(time: 10, unit: 'MINUTES') {
                        waitForQualityGate abortPipeline: true
                    }
                }
            }
            }
        }

        // =============================================================================
        // A partir de aqui, el despliegue (§3.1-3.5).
        // =============================================================================

        // El artefacto nace UNA sola vez, y es aqui. La imagen no se construye en staging ni
        // en production: alli se despliega esta misma, identificada por su etiqueta.
        stage('Empaquetar y publicar') {
            when { branch 'development' }
            steps {
                // El contexto de construccion es un directorio con un unico fichero, y no la
                // raiz del repositorio. Ver el encabezado de ci/Dockerfile.artefacto: con la
                // raiz como contexto, `.dockerignore` --que excluye **/target/-- dejaria el
                // JAR fuera, y quitar esa exclusion devolveria 81 MB de clases e informes al
                // contexto.
                //
                // Se copia el JAR que produjo la etapa `Construir`, el mismo que han recorrido
                // las 68 pruebas y el analisis estatico. La imagen NO recompila: si lo hiciera,
                // lo que se despliega seria un segundo binario distinto del verificado.
                sh '''
                    set -eu
                    rm -rf target/imagen && mkdir -p target/imagen
                    cp api/target/flow-board-*.jar target/imagen/app.jar
                    docker build -f ci/Dockerfile.artefacto -t "$IMAGEN" target/imagen

                    # `docker push` lo ejecuta el DEMONIO, que es el del anfitrion, asi que
                    # `localhost:5000` es correcto aqui aunque el cliente corra dentro del
                    # agente. No confundir con el `curl` de las etapas siguientes, que si sale
                    # del agente y necesita `host.docker.internal`.
                    docker push "$IMAGEN"
                '''
                echo "Publicado ${env.IMAGEN}"
            }
        }

        // §3.3 y §3.5 en una sola etapa, porque las hace un solo script.
        //
        // La logica de despliegue vive en `ci/desplegar.sh` y no escrita aqui, por la misma
        // razon que el analisis vive en `ci/analyze.sh`: asi desplegar a mano y desplegar
        // desde el pipeline son literalmente la misma operacion. Con dos implementaciones, la
        // que se usa para diagnosticar un problema acabaria dejando de reproducir la que lo
        // provoco. El mismo script lo invoca el job de reversion.
        //
        // El script comprueba que la imagen existe en el registro --guardian de "promocionar
        // y no reconstruir"--, despliega recreando solo el contenedor de la aplicacion, y
        // espera a que /actuator/health responda UP antes de dar el despliegue por bueno.
        stage('Desplegar y comprobar') {
            when { anyOf { branch 'development'; branch 'staging'; branch 'production' } }
            steps {
                // La configuracion del entorno --contrasena de su base de datos y clave de
                // firma de sus JWT-- llega como credencial de tipo fichero: se escribe en una
                // ruta temporal, se enmascara en la traza y desaparece al salir del bloque.
                withCredentials([file(credentialsId: "entorno-${env.BRANCH_NAME}", variable: 'ENV_FILE')]) {
                    sh '''
                        set -eu
                        # Por defecto el script usa `localhost`, que es lo correcto al lanzarlo
                        # en la maquina. Aqui corre DENTRO del agente, donde `localhost` es el
                        # del propio contenedor, asi que hay que nombrar al anfitrion. Ojo: esto
                        # afecta a `curl`, no a `docker`, que lo resuelve el demonio.
                        ANFITRION_DESPLIEGUE=host.docker.internal \
                            ./ci/desplegar.sh "$ENTORNO" "$COMMIT" "$ENV_FILE"
                    '''
                }
            }
        }

        // §1.4 llama a esto "la verificacion mas exigente del flujo", y solo tiene sentido aqui:
        // se ejecuta contra la aplicacion realmente desplegada, por la red y con su base de
        // datos real, de modo que verifica el artefacto y su despliegue, no solo el codigo.
        //
        // LA CONSECUENCIA QUE IMPORTA. Los builds de development y de staging publican el estado
        // del MISMO commit con el MISMO contexto. Si estas pruebas fallan, ese commit pasa a
        // rojo, y la regla de production --que exige ese contexto en verde-- rechaza el empuje.
        // Un fallo funcional detectado en preproduccion impide publicar, sin que nadie tenga que
        // acordarse de comprobarlo.
        stage('Pruebas de sistema') {
            when { branch 'staging' }
            steps {
                sh '''
                    set -eu
                    ./ci/pruebas-de-sistema.sh staging
                '''
            }
        }
    }

    post {
        always {
            // Las dos rutas: desde el reparto entre Surefire y Failsafe, indicar solo la
            // primera dejaria las pruebas de integracion fuera del informe del build.
            // Tres rutas: las dos tandas de Maven y el informe de Playwright, que la
            // configuracion de e2e/ genera cuando CI esta definida.
            junit allowEmptyResults: true,
                  testResults: 'api/target/surefire-reports/*.xml,api/target/failsafe-reports/*.xml,e2e/results.xml'
            archiveArtifacts artifacts: 'api/target/*.jar', fingerprint: true, allowEmptyArchive: true
            // Rastros, capturas y videos de las pruebas de sistema. Playwright solo los conserva
            // cuando algo falla --`retain-on-failure`--, asi que en un build verde este patron no
            // casa con nada y no archiva peso muerto. Cuando falla, es con lo que se diagnostica
            // sin tener que reproducirlo.
            archiveArtifacts artifacts: 'e2e/test-results/**', allowEmptyArchive: true
            // El informe de los escenarios de comportamiento, legible sin saber Java. Es la
            // mitad del argumento de escribirlos en Gherkin: que los pueda leer quien describe el
            // requisito, y no solo quien lo implementa.
            archiveArtifacts artifacts: 'api/target/cucumber-reports/**', allowEmptyArchive: true
            // El espacio de trabajo se limpia siempre: dos builds seguidos no deben poder
            // compartir residuos. El repositorio local de Maven vive fuera, en un volumen, de
            // modo que limpiar no obliga a descargar las dependencias otra vez.
            cleanWs()
        }
    }
}

// =====================================================================================
// Pipeline de FlowBoard.
//
// El fichero vive en la raiz del repositorio y no en la configuracion del servidor: §1.1
// exige que el proceso se defina como codigo y se versione junto con la aplicacion. La
// consecuencia practica es que cada rama lleva su propio proceso, de modo que un cambio en
// el pipeline se revisa en una peticion de fusion igual que un cambio en el codigo.
//
// ALCANCE DE ESTE INCREMENTO: las etapas de verificacion de §1.2, hasta la puerta de
// calidad. El empaquetado en imagen y el despliegue llegan en el siguiente; adelantarlos
// no tendria sentido mientras la verificacion no corra en verde, y arrastran un conjunto
// de problemas propio (secretos por entorno, comprobacion de salud con reintentos) que
// merece tratarse aparte.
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
                    // Identificador del commit. Todavia no se usa, pero es la etiqueta con la
                    // que se marcara la imagen en el incremento siguiente: la trazabilidad
                    // entre lo desplegado y lo construido depende de que sea el commit y no
                    // un numero de build.
                    env.COMMIT = sh(script: 'git rev-parse --short HEAD', returnStdout: true).trim()
                }
                echo "Rama ${env.BRANCH_NAME} - commit ${env.COMMIT}"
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
            steps {
                sh './mvnw -B test -Dfrontend.skip=true'
            }
        }

        // Segunda tanda: las que levantan un PostgreSQL real por Testcontainers y las de
        // comportamiento. Caras, y por eso van despues.
        stage('Pruebas de integracion') {
            steps {
                sh './mvnw -B verify -Dskip.unit.tests=true -Dfrontend.skip=true'
            }
        }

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
            steps {
                // Tiempo de espera propio, mas corto que el del pipeline: si el webhook no
                // llega, el fallo debe ser reconocible y no un build colgado media hora.
                timeout(time: 10, unit: 'MINUTES') {
                    waitForQualityGate abortPipeline: true
                }
            }
        }
    }

    post {
        always {
            // Las dos rutas: desde el reparto entre Surefire y Failsafe, indicar solo la
            // primera dejaria las pruebas de integracion fuera del informe del build.
            junit allowEmptyResults: true,
                  testResults: 'api/target/surefire-reports/*.xml,api/target/failsafe-reports/*.xml'
            archiveArtifacts artifacts: 'api/target/*.jar', fingerprint: true, allowEmptyArchive: true
            // El espacio de trabajo se limpia siempre: dos builds seguidos no deben poder
            // compartir residuos. El repositorio local de Maven vive fuera, en un volumen, de
            // modo que limpiar no obliga a descargar las dependencias otra vez.
            cleanWs()
        }
    }
}

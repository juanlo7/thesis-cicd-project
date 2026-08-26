pipeline {
    agent { label 'docker' }

    options {
        timestamps()
        timeout(time: 30, unit: 'MINUTES')
        buildDiscarder(logRotator(numToKeepStr: '20'))
        skipDefaultCheckout(true)
    }

    stages {

        stage('Preparar') {
            steps {
                checkout scm
                script {
                    //La imagen se etiqueta con el commit y no con el numero de build: asi la
                    //etiqueta que calcula staging o production es la misma que calculo development
                    env.COMMIT = sh(script: 'git rev-parse --short HEAD', returnStdout: true).trim()
                    env.IMAGEN = "localhost:5000/flowboard:${env.COMMIT}"

                    def entornos = ['development', 'staging', 'production']
                    env.ENTORNO = env.BRANCH_NAME in entornos ? env.BRANCH_NAME : ''
                }
                echo "Rama ${env.BRANCH_NAME} - commit ${env.COMMIT}" +
                     (env.ENTORNO ? " - despliega en ${env.ENTORNO}" : " - solo verificacion")
                sh '''
                    java -version
                    ./mvnw -v
                    docker version --format '{{.Client.Version}} / {{.Server.Version}}'
                '''
            }
        }

        stage('Construir') {
            when {
                not { anyOf { branch 'staging'; branch 'production' } }
            }
            steps {
                sh './mvnw -B clean package -DskipTests'
            }
        }

        stage('Pruebas unitarias y de arquitectura') {
            when {
                not { anyOf { branch 'staging'; branch 'production' } }
            }
            steps {
                //La interfaz ya se construyo en la etapa anterior y el espacio de trabajo sigue ahi
                sh './mvnw -B test -Dfrontend.skip=true'
            }
        }

        stage('Pruebas de integracion') {
            when {
                not { anyOf { branch 'staging'; branch 'production' } }
            }
            steps {
                sh './mvnw -B verify -Dskip.unit.tests=true -Dfrontend.skip=true'
            }
        }

        stage('Analisis y puerta de calidad') {
            when {
                not { anyOf { branch 'staging'; branch 'production' } }
            }
            options {
                //La edicion Community no analiza por rama: todas escriben en el mismo proyecto y
                //dos analisis a la vez se rechazan. El cerrojo cubre tambien la puerta, que lee
                //el resultado de ese analisis
                lock(resource: 'sonarqube', inversePrecedence: true)
            }
            stages {
                stage('Analisis estatico') {
                    steps {
                        withSonarQubeEnv('SonarQube local') {
                            sh 'SONAR_TOKEN="$SONAR_AUTH_TOKEN" ./ci/analyze.sh --skip-build'
                        }
                    }
                }

                stage('Puerta de calidad') {
                    steps {
                        //SonarQube avisa por webhook al terminar; el tiempo de espera propio evita
                        //que un webhook perdido cuelgue el build media hora
                        timeout(time: 10, unit: 'MINUTES') {
                            waitForQualityGate abortPipeline: true
                        }
                    }
                }
            }
        }

        stage('Empaquetar y publicar') {
            when { branch 'development' }
            steps {
                //El contexto es un directorio con el JAR ya verificado, no la raiz: `.dockerignore`
                //excluye **/target/ y dejaria el artefacto fuera. La imagen no recompila
                sh '''
                    set -eu
                    rm -rf target/imagen && mkdir -p target/imagen
                    cp api/target/flow-board-*.jar target/imagen/app.jar
                    docker build -f ci/Dockerfile.artefacto -t "$IMAGEN" target/imagen
                    docker push "$IMAGEN"
                '''
                echo "Publicado ${env.IMAGEN}"
            }
        }

        stage('Desplegar y comprobar') {
            when { anyOf { branch 'development'; branch 'staging'; branch 'production' } }
            steps {
                withCredentials([file(credentialsId: "entorno-${env.BRANCH_NAME}", variable: 'ENV_FILE')]) {
                    sh '''
                        set -eu
                        # `curl` corre dentro del agente, donde `localhost` es el propio contenedor.
                        # A `docker` no le afecta: lo resuelve el demonio del anfitrion
                        ANFITRION_DESPLIEGUE=host.docker.internal \
                            ./ci/desplegar.sh "$ENTORNO" "$COMMIT" "$ENV_FILE"
                    '''
                }
            }
        }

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
            junit allowEmptyResults: true,
                  testResults: 'api/target/surefire-reports/*.xml,api/target/failsafe-reports/*.xml,e2e/results.xml'
            archiveArtifacts artifacts: 'api/target/*.jar', fingerprint: true, allowEmptyArchive: true
            archiveArtifacts artifacts: 'e2e/test-results/**', allowEmptyArchive: true
            archiveArtifacts artifacts: 'api/target/cucumber-reports/**', allowEmptyArchive: true
            cleanWs()
        }
    }
}

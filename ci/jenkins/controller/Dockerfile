# Imagen propia y no la oficial a secas: los plugins y la desactivacion del asistente inicial
# forman parte de la definicion del servidor, y esa definicion va versionada. Construir esta
# imagen es, en la practica, instalar Jenkins.
FROM jenkins/jenkins:2.568.2-lts-jdk25

# Sin esto JCasC no llega a aplicarse: el asistente de primera ejecucion se interpone y deja el
# servidor a medio configurar, sin ningun mensaje que lo explique
ENV JAVA_OPTS="-Djenkins.install.runSetupWizard=false"

ENV CASC_JENKINS_CONFIG="/var/jenkins_home/casc/jenkins.yaml"

COPY --chown=jenkins:jenkins plugins.txt /usr/share/jenkins/ref/plugins.txt

# --latest false instala exactamente las versiones del fichero, tambien las transitivas: sin la
# opcion la imagen deja de ser reproducible aunque plugins.txt este fijado
RUN jenkins-plugin-cli --plugin-file /usr/share/jenkins/ref/plugins.txt --latest false

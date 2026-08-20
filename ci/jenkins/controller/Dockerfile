# =====================================================================================
# Controlador de Jenkins (§4.3 del diseno).
#
# Imagen propia y no la oficial a secas: los plugins y la desactivacion del asistente
# inicial forman parte de la definicion del servidor, y esa definicion tiene que estar
# versionada (§1.1). Construir la imagen es, en la practica, "instalar Jenkins".
#
# La etiqueta base va FIJADA. `lts` o `latest` harian que la imagen cambiase bajo los pies
# del proyecto. El JDK es el 25, el mismo con el que compila la aplicacion.
# =====================================================================================
FROM jenkins/jenkins:2.568.2-lts-jdk25

# Sin esto, JCasC no llega a aplicarse: el asistente de primera ejecucion se interpone,
# pide la contrasena generada en el arranque y deja el servidor a medio configurar. Es el
# fallo mas comun al automatizar Jenkins y no da ningun mensaje que lo explique.
ENV JAVA_OPTS="-Djenkins.install.runSetupWizard=false"

# Ruta del fichero de configuracion como codigo. Se monta desde el compose en modo lectura:
# el servidor no debe poder reescribir su propia definicion.
ENV CASC_JENKINS_CONFIG="/var/jenkins_home/casc/jenkins.yaml"

COPY --chown=jenkins:jenkins plugins.txt /usr/share/jenkins/ref/plugins.txt

# --latest false: obliga a instalar EXACTAMENTE las versiones del fichero, tambien en las
# dependencias. Sin la opcion, el cliente actualiza las transitivas a la ultima disponible y
# la imagen deja de ser reproducible aunque plugins.txt este fijado.
RUN jenkins-plugin-cli --plugin-file /usr/share/jenkins/ref/plugins.txt --latest false

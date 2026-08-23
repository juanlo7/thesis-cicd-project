# language: es
Característica: Gestión de tarjetas
  Como persona usuaria de FlowBoard
  quiero mover mis tarjetas entre listas
  para que el tablero refleje en qué punto está cada cosa.

  Antecedentes:
    Dado un usuario registrado llamado "Ana"
    Y que "Ana" ha creado el tablero "Trabajo de fin de grado"

  Escenario: Mover una tarjeta a la lista de completadas la marca como terminada
    Y "Ana" ha anadido la tarea "Redactar la memoria" a su lista de trabajo
    Cuando "Ana" mueve la tarea "Redactar la memoria" a la lista de completadas
    Entonces la tarea "Redactar la memoria" aparece como completada
    Y la tarea "Redactar la memoria" esta en la lista de completadas

  # El reverso del invariante anterior. Es el que se olvida al implementarlo, porque nadie piensa
  # en deshacer lo que acaba de hacer.
  Escenario: Sacar una tarjeta de completadas la devuelve a pendiente
    Y "Ana" ha anadido la tarea "Redactar la memoria" a su lista de trabajo
    Y "Ana" mueve la tarea "Redactar la memoria" a la lista de completadas
    Cuando "Ana" devuelve la tarea "Redactar la memoria" a su lista de trabajo
    Entonces la tarea "Redactar la memoria" aparece como pendiente
    Y la tarea "Redactar la memoria" esta en su lista de trabajo

  Escenario: Una tarjeta nueva nace pendiente y en la lista de trabajo
    Cuando "Ana" anade la tarea "Preparar la defensa" a su lista de trabajo
    Entonces la respuesta tiene estado 201
    Y la tarea "Preparar la defensa" aparece como pendiente
    Y la tarea "Preparar la defensa" esta en su lista de trabajo

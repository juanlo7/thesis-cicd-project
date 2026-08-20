# language: es
Característica: Gestión de tableros
  Como persona usuaria de FlowBoard
  quiero organizar mi trabajo en tableros, listas y tarjetas
  para llevar el control de lo que tengo pendiente y de lo que ya he terminado.

  Antecedentes:
    Dado un usuario registrado llamado "Ana"

  Escenario: Un tablero nuevo nace con su lista de trabajo y su lista de completadas
    Cuando Ana crea el tablero "Trabajo de fin de grado"
    Entonces el tablero tiene 2 listas
    Y Ana es propietaria del tablero
    Y el tablero está activo

  Escenario: Añadir una lista al tablero
    Dado que Ana ha creado el tablero "Trabajo de fin de grado"
    Cuando Ana añade la lista "En revisión" con capacidad 5
    Entonces el tablero tiene 3 listas
    Y existe una lista llamada "En revisión"

  Escenario: Mover una tarjeta a la lista de completadas la marca como terminada
    Dado que Ana ha creado el tablero "Trabajo de fin de grado"
    Y Ana ha añadido la tarea "Redactar la memoria" a su lista de trabajo
    Cuando Ana mueve la tarea a la lista de completadas
    Entonces la tarea aparece como completada

  Escenario: Un tablero bloqueado no admite listas nuevas
    Dado que Ana ha creado el tablero "Trabajo de fin de grado"
    Y Ana ha bloqueado el tablero
    Cuando Ana intenta añadir la lista "No debería entrar" con capacidad 5
    Entonces la operación es rechazada porque el tablero está bloqueado

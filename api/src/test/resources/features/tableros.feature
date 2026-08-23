# language: es
Característica: Gestión de tableros
  Como persona usuaria de FlowBoard
  quiero organizar mi trabajo en tableros y listas
  para llevar el control de lo que tengo pendiente y de lo que ya he terminado.

  Antecedentes:
    Dado un usuario registrado llamado "Ana"

  Escenario: Un tablero nuevo nace con su lista de trabajo y su lista de completadas
    Cuando "Ana" crea el tablero "Trabajo de fin de grado"
    Entonces el tablero tiene 2 listas
    Y "Ana" es propietario del tablero
    Y el tablero esta activo

  Escenario: Añadir una lista al tablero
    Dado que "Ana" ha creado el tablero "Trabajo de fin de grado"
    Cuando "Ana" anade la lista "En revisión" con capacidad 5
    Entonces la respuesta tiene estado 201
    Y existe una lista llamada "En revisión"

  Escenario: Un tablero bloqueado no admite listas nuevas
    Dado que "Ana" ha creado el tablero "Trabajo de fin de grado"
    Y "Ana" ha bloqueado el tablero
    # 423 Locked: la petición no es incorrecta, es el tablero el que está en un estado que no
    # admite la operación. Devolver 400 lo confundía con un error del cliente.
    Cuando "Ana" intenta anadir la lista "No debería entrar" con capacidad 5
    Entonces la respuesta tiene estado 423
    Y no existe ninguna lista llamada "No debería entrar"

  Escenario: El tablero recién creado aparece en el listado de su propietaria
    Dado que "Ana" ha creado el tablero "Trabajo de fin de grado"
    Cuando "Ana" consulta sus tableros
    Entonces la respuesta tiene estado 200
    Y el listado devuelve 1 tableros

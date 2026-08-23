# language: es
Característica: Propiedad del tablero
  Como propietaria de un tablero
  quiero que nadie pueda arrebatarme el control
  para no perder acceso a mi propio trabajo.

  Antecedentes:
    Dado un usuario registrado llamado "Ana"
    Y que "Ana" ha creado el tablero "Trabajo de fin de grado"

  Escenario: El propietario no puede ser degradado
    Cuando "Ana" intenta degradar al propietario a lector
    Entonces la respuesta tiene estado 400
    Y el propietario sigue siendo miembro con rol "OWNER"

  Escenario: El propietario no puede ser eliminado del tablero
    Cuando "Ana" intenta eliminar al propietario del tablero
    Entonces la respuesta tiene estado 400
    Y el propietario sigue siendo miembro con rol "OWNER"
    Y el tablero tiene 1 miembros

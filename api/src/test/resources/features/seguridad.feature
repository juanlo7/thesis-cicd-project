# language: es
Característica: Contrato de seguridad de la API
  Como responsable del sistema
  quiero que la API distinga no haber iniciado sesión de no tener permiso
  para que el cliente sepa si debe pedir credenciales o mostrar un aviso.

  # Esta característica es la que la versión anterior de estos escenarios no podía comprobar:
  # entrando por el puerto de entrada del dominio no hay token, ni filtro, ni código de estado.

  Esquema del escenario: Sin una sesión válida la API responde 401
    Dado <situacion>
    Cuando consulta el listado de tableros
    Entonces la respuesta tiene estado 401

    Ejemplos:
      | situacion                        |
      | una persona sin sesion iniciada  |
      | una persona con un token corrupto |

  Escenario: Un tablero que no existe responde 404
    Dado un usuario registrado llamado "Ana"
    Cuando consulta un tablero que no existe
    Entonces la respuesta tiene estado 404

  Escenario: Quien no es miembro no puede leer el tablero
    Dado un usuario registrado llamado "Ana"
    Y que "Ana" ha creado el tablero "Trabajo de fin de grado"
    Y otro usuario registrado llamado "Bruno"
    Y "Bruno" inicia sesion
    Cuando "Bruno" consulta el tablero de otra persona
    Entonces la respuesta tiene estado 403

  Escenario: Quien no es propietario no puede eliminar el tablero
    Dado un usuario registrado llamado "Ana"
    Y que "Ana" ha creado el tablero "Trabajo de fin de grado"
    Y otro usuario registrado llamado "Bruno"
    Y "Bruno" inicia sesion
    Cuando "Bruno" intenta eliminar el tablero de otra persona
    Entonces la respuesta tiene estado 403

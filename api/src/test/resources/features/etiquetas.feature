# language: es
Característica: Gestión de etiquetas
  Como persona usuaria de FlowBoard
  quiero etiquetar mis tarjetas
  para poder agruparlas por criterios propios.

  Antecedentes:
    Dado un usuario registrado llamado "Ana"
    Y que "Ana" ha creado el tablero "Trabajo de fin de grado"

  Escenario: Crear una etiqueta
    Cuando "Ana" crea la etiqueta "Urgente"
    Entonces la respuesta tiene estado 201
    Y el tablero tiene 1 etiquetas
    Y existe una etiqueta llamada "Urgente"

  Escenario: No puede haber dos etiquetas con el mismo nombre
    Y "Ana" ha creado la etiqueta "Urgente"
    Cuando "Ana" intenta crear otra etiqueta llamada "Urgente"
    Entonces la respuesta tiene estado 400
    Y el tablero tiene 1 etiquetas

  Escenario: Renombrar una etiqueta
    Y "Ana" ha creado la etiqueta "Urgente"
    Cuando "Ana" renombra la etiqueta "Urgente" como "Prioritaria"
    Entonces la respuesta tiene estado 200
    Y existe una etiqueta llamada "Prioritaria"

  # Lo que importa no es que la etiqueta desaparezca del tablero, sino que se arranque tambien de
  # las tarjetas que la llevaban: si no, quedarian apuntando a algo que ya no existe.
  Escenario: Al eliminar una etiqueta desaparece también de las tarjetas
    Y "Ana" ha anadido la tarea "Redactar la memoria" a su lista de trabajo
    Y "Ana" ha creado la etiqueta "Urgente"
    Y "Ana" ha puesto la etiqueta "Urgente" a la tarea "Redactar la memoria"
    Cuando "Ana" elimina la etiqueta "Urgente"
    Entonces la respuesta tiene estado 200
    Y el tablero tiene 0 etiquetas
    Y la tarea "Redactar la memoria" ya no lleva la etiqueta "Urgente"

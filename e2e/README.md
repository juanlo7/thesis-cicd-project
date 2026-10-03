# Pruebas de sistema (Playwright)

Ejercitan la aplicacion ya desplegada, por la red y con su base de datos real, asi que verifican
el artefacto y su despliegue y no solo el codigo. Por eso se ejecutan despues del despliegue y no
durante la construccion.

`@playwright/test` va sin `^`, en una version exacta. El pipeline no instala navegadores en el
agente: ejecuta las pruebas dentro de la imagen oficial `mcr.microsoft.com/playwright`, cuya
etiqueta determina que navegadores lleva. Si la biblioteca y la imagen se separan, Playwright avisa
de que los navegadores no corresponden a su version. Ya paso una vez, con `^1.49.1` declarado y la
1.62.1 instalada, asi que al cambiar de version hay que mover las dos cosas: la dependencia de
aqui y la etiqueta en `ci/pruebas-de-sistema.sh`.

Requiere Node 20 o superior. El proyecto descarga un Node 22 durante el build de Maven, que sirve:

```bash
export PATH="../frontend/node:$PATH"   # si tu Node del sistema es anterior a la 20
npm ci
npm run install-browsers               # solo la primera vez
BASE_URL=http://localhost:8082 MAILPIT_URL=http://localhost:8025 npm test   # contra preproduccion
```

Los localizadores son siempre `data-testid`, nunca clases CSS ni texto visible: ambos cambian con
frecuencia y son la principal causa de fragilidad en este tipo de pruebas.

Hay tres ficheros de pruebas, con cinco pruebas en total:

- `smoke.spec.ts`: tres comprobaciones de humo. El health check responde `UP`, la raiz lleva al
  formulario de acceso y una ruta profunda de la SPA sobrevive a una recarga.
- `recorrido-completo.spec.ts`: registro con el codigo leido del buzon, creacion de un tablero, una
  lista y una tarjeta, movimiento de la tarjeta a completadas, que la marca como terminada, e
  historial con entradas.
- `invariante-bloqueo.spec.ts`: un tablero bloqueado no admite listas nuevas, ni desde la interfaz
  ni llamando a la API con el token de la sesion.

El codigo de registro llega por correo y se lee de Mailpit, que solo existe en preproduccion; por
eso las pruebas necesitan `MAILPIT_URL`. Cada prueba se registra con una direccion distinta, asi
que pueden ejecutarse en paralelo sin vaciar el buzon.

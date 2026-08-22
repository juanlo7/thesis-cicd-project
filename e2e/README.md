# Pruebas de sistema (Playwright)

Ejercitan la aplicacion **ya desplegada**, a traves de la red y con su base de datos real. Por eso
se ejecutan despues del despliegue y no durante la construccion: verifican el artefacto y su
despliegue, no solo el codigo.

## La version esta fijada, y no por manía

`@playwright/test` va **sin `^`**, en una version exacta. El pipeline no instala navegadores en el
agente: ejecuta las pruebas dentro de la imagen oficial `mcr.microsoft.com/playwright`, cuya
etiqueta determina que navegadores lleva. Si la biblioteca y la imagen se separan, Playwright avisa
de que los navegadores no corresponden a su version y las pruebas dejan de ser fiables.

Ya habia pasado: el fichero declaraba `^1.49.1` y el *lock* tenia instalada la **1.62.1**. Al
cambiar de version hay que mover **las dos cosas a la vez**: la dependencia de aqui y la etiqueta
de la imagen en `ci/pruebas-de-sistema.sh`.

**Requiere Node 20 o superior** (Playwright no arranca con versiones anteriores). El proyecto
descarga un Node 22 durante el build de Maven, que sirve para esto:

```bash
export PATH="../frontend/node:$PATH"   # si tu Node del sistema es anterior a la 20
npm ci
npm run install-browsers               # solo la primera vez
BASE_URL=http://localhost:8080 npm test
```

## Estado

De momento solo hay una comprobacion de humo. La bateria de los recorridos principales
(registro, acceso, creacion de tablero, listas, tarjetas, etiquetas, miembros e historial) se
escribira sobre esta base.

## Convencion de localizadores

Siempre `data-testid`, nunca clases CSS ni texto visible: ambos cambian con frecuencia y son la
principal causa de fragilidad en este tipo de pruebas. La interfaz ya los lleva puestos.

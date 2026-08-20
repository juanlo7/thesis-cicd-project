# Pruebas de sistema (Playwright)

Ejercitan la aplicacion **ya desplegada**, a traves de la red y con su base de datos real. Por eso
se ejecutan despues del despliegue y no durante la construccion: verifican el artefacto y su
despliegue, no solo el codigo.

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

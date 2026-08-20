import { defineConfig, devices } from '@playwright/test';

/**
 * Pruebas de sistema.
 *
 * Se ejecutan contra un entorno ya desplegado (normalmente preproduccion), no contra un
 * servidor levantado por la propia bateria: verifican el artefacto y su despliegue, no solo
 * el codigo. De ahi que no haya `webServer` en esta configuracion.
 *
 *   BASE_URL=http://localhost:8080 npm test
 */
const baseURL = process.env.BASE_URL ?? 'http://localhost:8080';

export default defineConfig({
  testDir: './tests',
  // En integracion continua no se permiten pruebas marcadas como `only` por descuido.
  forbidOnly: !!process.env.CI,
  // Un reintento en CI: absorbe fallos de red puntuales sin enmascarar los reproducibles.
  retries: process.env.CI ? 1 : 0,
  workers: process.env.CI ? 1 : undefined,
  reporter: process.env.CI ? [['list'], ['junit', { outputFile: 'results.xml' }]] : [['html']],

  use: {
    baseURL,
    // Solo se conservan los rastros de lo que falla: son utiles para diagnosticar y pesados.
    trace: 'retain-on-failure',
    screenshot: 'only-on-failure',
    video: 'retain-on-failure',
  },

  projects: [
    { name: 'chromium', use: { ...devices['Desktop Chrome'] } },
    // Firefox y WebKit quedan preparados para cuando la bateria este escrita.
    // { name: 'firefox', use: { ...devices['Desktop Firefox'] } },
    // { name: 'webkit',  use: { ...devices['Desktop Safari'] } },
  ],
});

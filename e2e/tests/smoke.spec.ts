import { expect, test } from '@playwright/test';

/**
 * Comprobacion minima de que el entorno desplegado responde y la interfaz se monta.
 *
 * Es deliberadamente corta: sirve para validar el cableado y como plantilla de las pruebas
 * de los recorridos principales, que se escribiran despues. Todos los localizadores usan
 * `data-testid`, ya presentes en la interfaz, y nunca clases CSS ni texto visible.
 */
test.describe('humo', () => {
  test('el entorno desplegado esta sano', async ({ request }) => {
    const response = await request.get('/actuator/health');
    expect(response.ok()).toBeTruthy();
    expect((await response.json()).status).toBe('UP');
  });

  test('la aplicacion redirige a la pantalla de acceso sin sesion', async ({ page }) => {
    await page.goto('/');
    await expect(page.getByTestId('login-form')).toBeVisible();
    await expect(page.getByTestId('login-email')).toBeVisible();
    await expect(page.getByTestId('login-submit')).toBeVisible();
  });

  test('una ruta profunda sobrevive a la recarga', async ({ page }) => {
    // Comprueba el fallback de rutas del servidor: sin el, esto daria 404.
    await page.goto('/boards/00000000-0000-0000-0000-000000000000');
    await expect(page.getByTestId('login-form')).toBeVisible();
  });
});

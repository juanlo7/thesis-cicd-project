import { expect, test } from '@playwright/test';
import { registrarYEntrar, tokenDeLaSesion } from './apoyo/sesion';

/**
 * Un tablero bloqueado no admite listas nuevas.
 *
 * La regla vive en el agregado `Board` y ya la cubre un escenario de comportamiento. Lo que se
 * comprueba aqui es distinto: que **el sistema desplegado** la respeta, en sus dos capas y por
 * separado.
 *
 *   - La interfaz deshabilita el boton, que es buena experiencia de uso.
 *   - El servidor **rechaza la peticion**, que es lo unico que de verdad protege el dominio.
 *
 * Son cosas independientes y conviene no confundirlas: una interfaz que esconde un boton no
 * demuestra nada sobre el backend, y un cliente cualquiera --curl, sin ir mas lejos-- no pasa
 * por esa interfaz. De ahi que la segunda mitad de la prueba ataque la API directamente, con el
 * mismo token que el navegador esta usando.
 */
test.describe('invariante del tablero bloqueado', () => {
  test.setTimeout(90_000);

  test('ni la interfaz lo permite ni el servidor lo acepta', async ({ page, request }) => {
    await registrarYEntrar(page);

    await page.getByTestId('create-board-button').click();
    await page.getByTestId('create-board-name').fill('Tablero que se bloquea');
    await page.getByTestId('create-board-submit').click();
    await expect(page.getByTestId('board-page')).toBeVisible();

    const idTablero = page.url().split('/boards/')[1];
    expect(idTablero, 'no se pudo deducir el identificador del tablero de la URL').toBeTruthy();

    // Antes de bloquear, anadir listas esta permitido.
    await expect(page.getByTestId('add-list-button')).toBeEnabled();

    // --- Bloquear ---------------------------------------------------------------------------
    await page.getByTestId('board-toggle-lock').click();
    // La interfaz muestra el estado traducido, no el valor del dominio.
    await expect(page.getByTestId('board-state')).toHaveText('BLOQUEADO');
    await expect(page.getByTestId('board-locked-notice')).toBeVisible();

    // --- La interfaz lo impide ----------------------------------------------------------------
    await expect(page.getByTestId('add-list-button')).toBeDisabled();

    // --- Y el servidor tambien, que es lo que importa -----------------------------------------
    const token = await tokenDeLaSesion(page);
    const respuesta = await request.post(`/api/app/v1/boards/${idTablero}/lists`, {
      headers: { Authorization: `Bearer ${token}`, 'Content-Type': 'application/json' },
      data: { name: 'No deberia entrar', maxSize: 5 },
      failOnStatusCode: false,
    });

    expect(
      respuesta.ok(),
      `el servidor acepto una lista en un tablero bloqueado (HTTP ${respuesta.status()})`,
    ).toBeFalsy();

    // Y no basta con que responda un error: hay que comprobar que la lista no entro.
    await page.getByTestId('board-refresh').click();
    await expect(
      page.getByTestId(/^list-title-/).filter({ hasText: 'No deberia entrar' }),
    ).toHaveCount(0);
  });
});

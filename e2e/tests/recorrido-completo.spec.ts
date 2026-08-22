import { expect, test } from '@playwright/test';
import { registrarYEntrar } from './apoyo/sesion';

/**
 * El recorrido critico de FlowBoard, de punta a punta y sobre el entorno desplegado.
 *
 * Un solo camino largo en lugar de muchas comprobaciones sueltas, y a proposito: lo que estas
 * pruebas aportan sobre las unitarias no es cubrir mas casos --para eso ya estan aquellas, que
 * son mas baratas y mas precisas-- sino comprobar que las piezas encajan cuando el codigo esta
 * empaquetado en una imagen, desplegado en un contenedor, hablando por la red con su base de
 * datos real. Un camino largo ejercita esa cadena entera; veinte comprobaciones cortas la
 * ejercitarian veinte veces sin anadir nada.
 */
test.describe('recorrido critico', () => {
  // El registro espera a que llegue un correo y la aplicacion arranca contenedores por debajo:
  // el plazo por defecto de Playwright se queda corto en la primera ejecucion.
  test.setTimeout(90_000);

  test('de registrarse a ver el historial del tablero', async ({ page }) => {
    // --- Registro en dos pasos -------------------------------------------------------------
    const usuario = await registrarYEntrar(page);
    await expect(page.getByTestId('boards-empty')).toBeVisible();

    // --- Crear un tablero -------------------------------------------------------------------
    // Al crearse nacen sus dos listas: la de trabajo y la de completadas, que el dominio marca
    // como no eliminable.
    const nombreTablero = `Tablero de ${usuario.correo.split('@')[0]}`;
    await page.getByTestId('create-board-button').click();
    await page.getByTestId('create-board-name').fill(nombreTablero);
    await page.getByTestId('create-board-submit').click();

    await expect(page.getByTestId('board-page')).toBeVisible();
    await expect(page.getByTestId('board-title')).toHaveText(nombreTablero);

    // --- Las dos listas iniciales ------------------------------------------------------------
    await expect(page.getByTestId('board-lists')).toBeVisible();

    // Se identifican por su distintivo, no por su titulo: el titulo lo elige quien crea el
    // tablero, mientras que ser la lista de completadas es una propiedad del dominio.
    const idListaTrabajo = await idDeLaLista(page, 'LISTA');
    const idListaCompletadas = await idDeLaLista(page, 'COMPLETADAS');
    expect(idListaTrabajo).not.toEqual(idListaCompletadas);

    // --- Crear una lista mas -----------------------------------------------------------------
    await page.getByTestId('add-list-button').click();
    await page.getByTestId('list-form-name').fill('En revision');
    await page.getByTestId('list-form-submit').click();
    await expect(
      page.getByTestId(/^list-title-/).filter({ hasText: 'En revision' }),
    ).toBeVisible();

    // --- Crear una tarjeta -------------------------------------------------------------------
    await page.getByTestId(`add-card-button-${idListaTrabajo}`).click();
    await page.getByTestId('card-form-name').fill('Redactar el capitulo');
    await page.getByTestId('card-form-submit').click();

    const tarjeta = page.getByTestId(/^card-open-/).first();
    await expect(tarjeta).toBeVisible();

    // --- INVARIANTE: mover a completadas completa la tarjeta sola ----------------------------
    // Nadie marca la tarjeta como completada: la regla vive en el agregado y se dispara al
    // mover. Comprobarla aqui verifica que sigue viva despues de recorrer el mapeo a JPA, la
    // base de datos y la vuelta hasta la interfaz.
    await tarjeta.click();
    await expect(page.getByTestId('card-detail-state')).toHaveText('PENDIENTE');
    await page.getByTestId('card-detail-move').click();
    await page.getByTestId('move-card-target').selectOption(idListaCompletadas);
    await page.getByTestId('move-card-submit').click();

    // El detalle sigue abierto y se actualiza solo: la tarjeta pasa a COMPLETADA sin que nadie
    // la marque, que es exactamente la regla que se queria comprobar.
    await expect(page.getByTestId('card-detail-state')).toHaveText('COMPLETADA');
    await page.getByTestId('card-detail-modal-close').click();

    // --- El historial recogio lo que ha pasado -----------------------------------------------
    // Es la parte de la aplicacion con mas piezas encadenadas: cada metodo del agregado registra
    // un evento, el servicio los publica al guardar y un oyente los persiste. Si algo de esa
    // cadena se rompe al desplegar, el historial se queda vacio y nada mas falla.
    const historial = page.getByTestId('history-panel');
    await expect(historial).toBeVisible();
    await expect(historial.getByTestId(/^history-entry-/).first()).toBeVisible();
  });
});

/** Identificador de la lista que lleva el distintivo indicado (`LISTA` o `COMPLETADAS`). */
async function idDeLaLista(page: import('@playwright/test').Page, distintivo: string): Promise<string> {
  const insignia = page.getByTestId(/^list-badge-/).filter({ hasText: distintivo }).first();
  await expect(insignia).toBeVisible();
  return (await insignia.getAttribute('data-testid'))!.replace('list-badge-', '');
}

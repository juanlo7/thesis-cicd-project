import { expect, Page } from '@playwright/test';
import { esperarCodigoDeAcceso } from './correo';

/**
 * Alta de un usuario nuevo, recorriendo el registro completo por la interfaz.
 *
 * Se hace por la interfaz y no llamando a la API porque el registro en dos pasos --formulario,
 * correo, validacion-- es justo uno de los recorridos que estas pruebas tienen que cubrir. Que
 * ademas deje la sesion iniciada es un efecto util, no el objetivo.
 */
export interface UsuarioDePrueba {
  nombre: string;
  correo: string;
  contrasena: string;
}

/**
 * Direccion distinta en cada llamada.
 *
 * El entorno conserva su base de datos entre despliegues: una direccion fija haria que la
 * segunda ejecucion fallase con "este email ya esta en uso", y el fallo aparecerìa como un
 * error de la prueba cuando en realidad seria un residuo de la anterior. El dominio `.test`
 * esta reservado por la RFC 2606 y no existe, de modo que ningun correo podria salir aunque el
 * entorno estuviera mal configurado.
 */
function direccionUnica(): string {
  const marca = `${Date.now()}-${Math.random().toString(36).slice(2, 8)}`;
  return `e2e-${marca}@flowboard.test`;
}

/**
 * Registra un usuario y lo deja con la sesion iniciada en `/boards`.
 *
 * Devuelve sus credenciales por si la prueba necesita volver a entrar.
 */
export async function registrarYEntrar(page: Page): Promise<UsuarioDePrueba> {
  const usuario: UsuarioDePrueba = {
    nombre: 'Usuario de sistema',
    correo: direccionUnica(),
    contrasena: 'Secreta123',
  };

  await page.goto('/register');
  await page.getByTestId('register-name').fill(usuario.nombre);
  await page.getByTestId('register-email').fill(usuario.correo);
  await page.getByTestId('register-password').fill(usuario.contrasena);
  await page.getByTestId('register-password-confirm').fill(usuario.contrasena);
  await page.getByTestId('register-submit').click();

  // La aplicacion lleva sola a la pantalla de validacion.
  await expect(page.getByTestId('verify-form')).toBeVisible();

  const codigo = await esperarCodigoDeAcceso(usuario.correo);
  await page.getByTestId('verify-code').fill(codigo);
  await page.getByTestId('verify-submit').click();

  // Validar devuelve los tokens y la aplicacion entra directa al listado de tableros.
  await expect(page.getByTestId('boards-page')).toBeVisible();
  return usuario;
}

/**
 * Token de acceso de la sesion abierta en el navegador.
 *
 * Lo usan las comprobaciones que atacan la API directamente. No es una puerta trasera: es el
 * mismo token que el navegador esta usando, leido de donde la aplicacion lo guarda, y sirve
 * para comprobar que el backend defiende una regla **aunque** la interfaz ya la respete. Una
 * interfaz que deshabilita un boton no demuestra que el servidor rechace la peticion.
 */
export async function tokenDeLaSesion(page: Page): Promise<string> {
  const token = await page.evaluate(() => localStorage.getItem('flowboard.accessToken'));
  expect(token, 'no hay sesion iniciada en el navegador').toBeTruthy();
  return token as string;
}

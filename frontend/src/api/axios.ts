import axios, { AxiosError, type AxiosInstance } from 'axios';
import type { ApiErrorResponse } from '../types/api';
import { clearSession, readSession } from './session';

/**
 * The single Axios instance. Nothing else in the application configures HTTP.
 *
 * `baseURL` is relative on purpose: in production the backend serves the frontend, so both share an
 * origin; in development Vite proxies `/api` to port 8080. The application code never knows the
 * difference, and there is no per-environment base URL to configure.
 */
export const api: AxiosInstance = axios.create({
  baseURL: '/api',
  headers: { 'Content-Type': 'application/json' },
});

api.interceptors.request.use((config) => {
  const session = readSession();
  if (session) {
    config.headers.Authorization = `Bearer ${session.accessToken}`;
  }
  return config;
});

/** Where to send the browser when the session turns out to be invalid. */
const LOGIN_PATH = '/login';

api.interceptors.response.use(
  (response) => response,
  (error: AxiosError) => {
    // The backend answers 401 only when authentication itself failed (no token, expired token,
    // unknown user). A 403 means the session is fine but the user lacks permission on that board,
    // which must NOT log them out.
    if (error.response?.status === 401) {
      clearSession();
      if (window.location.pathname !== LOGIN_PATH) {
        window.location.assign(LOGIN_PATH);
      }
    }
    return Promise.reject(error);
  },
);

/**
 * Turns any thrown value into a message that can be shown to the user, in Spanish.
 *
 * Board endpoints answer with `ApiErrorResponse`; auth endpoints answer with `TokenResponse`, whose
 * error field is the awkward `"error message"` key.
 */
export function toErrorMessage(
  error: unknown,
  fallback = 'Ha ocurrido un error inesperado.',
): string {
  if (!axios.isAxiosError(error)) {
    return fallback;
  }

  if (!error.response) {
    return 'No se ha podido contactar con el servidor.';
  }

  const data: unknown = error.response.data;

  if (typeof data === 'string' && data.trim() !== '') {
    return stripSurroundingQuotes(data);
  }

  if (typeof data === 'object' && data !== null) {
    const record = data as Record<string, unknown>;

    const authMessage = record['error message'];
    if (typeof authMessage === 'string' && authMessage.trim() !== '') {
      return authMessage;
    }

    const apiMessage = (record as unknown as ApiErrorResponse).message;
    if (typeof apiMessage === 'string' && apiMessage.trim() !== '') {
      return apiMessage;
    }
  }

  return fallback;
}

/** `/api/auth/register` answers with a JSON string literal, quotes included. */
export function stripSurroundingQuotes(value: string): string {
  return value.replace(/^"(.*)"$/s, '$1');
}

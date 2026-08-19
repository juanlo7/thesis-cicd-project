import type { Session } from '../types/auth';

/**
 * Session persistence.
 *
 * The token lives in `localStorage`, which is readable from JavaScript and therefore exposed to
 * XSS. An `httpOnly` cookie would be safer, but it would require changing the backend's
 * authentication mechanism, which is out of scope for this refactor. Documented as a conscious
 * limitation.
 */

const ACCESS_TOKEN_KEY = 'flowboard.accessToken';
const REFRESH_TOKEN_KEY = 'flowboard.refreshToken';
const EMAIL_KEY = 'flowboard.email';

export function readSession(): Session | null {
  const accessToken = localStorage.getItem(ACCESS_TOKEN_KEY);
  const email = localStorage.getItem(EMAIL_KEY);
  if (!accessToken || !email) {
    return null;
  }
  return { accessToken, refreshToken: localStorage.getItem(REFRESH_TOKEN_KEY), email };
}

export function writeSession(session: Session): void {
  localStorage.setItem(ACCESS_TOKEN_KEY, session.accessToken);
  localStorage.setItem(EMAIL_KEY, session.email);
  if (session.refreshToken) {
    localStorage.setItem(REFRESH_TOKEN_KEY, session.refreshToken);
  } else {
    localStorage.removeItem(REFRESH_TOKEN_KEY);
  }
}

export function clearSession(): void {
  localStorage.removeItem(ACCESS_TOKEN_KEY);
  localStorage.removeItem(REFRESH_TOKEN_KEY);
  localStorage.removeItem(EMAIL_KEY);
}

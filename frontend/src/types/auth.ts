/**
 * Auth contract, mirrored from `adapters/rest/dto/**\/auth`.
 *
 * `TokenResponseDTO` renames its JSON keys, and one of them contains a space
 * (`"error message"`), so the field names below are not free choices.
 */
export interface TokenResponse {
  access_token: string | null;
  refresh_token: string | null;
  'error message': string | null;
}

export interface RegisterRequest {
  userName: string;
  email: string;
  password: string;
}

export interface LoginRequest {
  email: string;
  password: string;
}

export interface ValidateRequest {
  /** Three uppercase alphanumeric characters, emailed on registration. */
  code: string;
  email: string;
}

export interface Session {
  accessToken: string;
  refreshToken: string | null;
  email: string;
}

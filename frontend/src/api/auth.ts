import type {
  LoginRequest,
  RegisterRequest,
  Session,
  TokenResponse,
  ValidateRequest,
} from '../types/auth';
import { api, stripSurroundingQuotes } from './axios';

/**
 * Two-step registration: register, receive a code by email, then validate the code to get tokens.
 * `register` itself returns no tokens.
 */
export async function register(request: RegisterRequest): Promise<string> {
  // The endpoint answers with a plain quoted string, not a JSON object.
  const { data } = await api.post<string>('/auth/register', request, {
    responseType: 'text',
    transformResponse: [(value: string) => value],
  });
  return stripSurroundingQuotes(data);
}

export async function validate(request: ValidateRequest): Promise<Session> {
  const { data } = await api.post<TokenResponse>('/auth/validate', request);
  return toSession(data, request.email);
}

export async function login(request: LoginRequest): Promise<Session> {
  const { data } = await api.post<TokenResponse>('/auth/login', request);
  return toSession(data, request.email);
}

/**
 * A 200 with a null `access_token` is a real possibility in this contract, so it is checked here
 * rather than assumed away.
 */
function toSession(response: TokenResponse, email: string): Session {
  if (!response.access_token) {
    throw new Error(response['error message'] ?? 'El servidor no ha devuelto un token de acceso.');
  }
  return {
    accessToken: response.access_token,
    refreshToken: response.refresh_token,
    email,
  };
}

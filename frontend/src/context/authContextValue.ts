import { createContext } from 'react';
import type { Session } from '../types/auth';

export interface AuthContextValue {
  session: Session | null;
  isAuthenticated: boolean;
  signIn: (session: Session) => void;
  signOut: () => void;
}

/**
 * Kept apart from the provider component so that the module exports either components or plain
 * values, never both — which is what React Fast Refresh needs to work reliably.
 */
export const AuthContext = createContext<AuthContextValue | null>(null);

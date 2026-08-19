import { useState, type SubmitEvent } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { login } from '../../api/auth';
import { toErrorMessage } from '../../api/axios';
import AuthLayout from '../../components/AuthLayout';
import styles from '../../components/AuthLayout.module.css';
import ErrorBanner from '../../components/ErrorBanner';
import { useAuth } from '../../hooks/useAuth';

interface LoginLocationState {
  from?: string;
}

export default function LoginPage() {
  const { signIn } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();

  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  const redirectTo = (location.state as LoginLocationState | null)?.from ?? '/boards';

  async function handleSubmit(event: SubmitEvent<HTMLFormElement>): Promise<void> {
    event.preventDefault();
    setError(null);

    if (email.trim() === '' || password === '') {
      setError('Introduce el correo y la contraseña.');
      return;
    }

    setSubmitting(true);
    try {
      signIn(await login({ email: email.trim(), password }));
      void navigate(redirectTo, { replace: true });
    } catch (caught) {
      setError(toErrorMessage(caught, 'Credenciales incorrectas.'));
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <AuthLayout
      title="Inicia sesión para continuar"
      footer={
        <>
          ¿No tienes cuenta? <Link to="/register">Regístrate</Link>
        </>
      }
    >
      {error && <ErrorBanner message={error} onDismiss={() => setError(null)} />}

      <form onSubmit={(e) => void handleSubmit(e)} data-testid="login-form" noValidate>
        <div className={styles.Field}>
          <label htmlFor="login-email">Correo electrónico</label>
          <input
            id="login-email"
            type="email"
            autoComplete="email"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            data-testid="login-email"
          />
        </div>

        <div className={styles.Field}>
          <label htmlFor="login-password">Contraseña</label>
          <input
            id="login-password"
            type="password"
            autoComplete="current-password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            data-testid="login-password"
          />
        </div>

        <button
          type="submit"
          className={styles.Submit}
          disabled={submitting}
          data-testid="login-submit"
        >
          {submitting ? 'Entrando…' : 'Entrar'}
        </button>
      </form>
    </AuthLayout>
  );
}

import { useState, type SubmitEvent } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { validate as validateCode } from '../../api/auth';
import { toErrorMessage } from '../../api/axios';
import AuthLayout from '../../components/AuthLayout';
import styles from '../../components/AuthLayout.module.css';
import ErrorBanner from '../../components/ErrorBanner';
import { useAuth } from '../../hooks/useAuth';

/** The backend generates 3 characters from A-Z and 0-9 (see `AuthServiceImpl.generateRandomCode`). */
const CODE_LENGTH = 3;

interface VerifyLocationState {
  email?: string;
}

export default function VerifyPage() {
  const { signIn } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();

  const emailFromRegistration = (location.state as VerifyLocationState | null)?.email ?? '';

  const [email, setEmail] = useState(emailFromRegistration);
  const [code, setCode] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  async function handleSubmit(event: SubmitEvent<HTMLFormElement>): Promise<void> {
    event.preventDefault();
    setError(null);

    if (email.trim() === '') {
      setError('Introduce el correo con el que te registraste.');
      return;
    }
    if (code.trim().length !== CODE_LENGTH) {
      setError(`El código tiene ${String(CODE_LENGTH)} caracteres.`);
      return;
    }

    setSubmitting(true);
    try {
      signIn(await validateCode({ code: code.trim().toUpperCase(), email: email.trim() }));
      void navigate('/boards', { replace: true });
    } catch (caught) {
      setError(toErrorMessage(caught, 'El código no es válido o ha caducado.'));
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <AuthLayout
      title="Verifica tu correo"
      footer={
        <>
          ¿Necesitas empezar de nuevo? <Link to="/register">Vuelve al registro</Link>
        </>
      }
    >
      <p className={styles.Hint}>
        Te hemos enviado un código de {CODE_LENGTH} caracteres. Caduca a los pocos minutos.
      </p>

      {error && <ErrorBanner message={error} onDismiss={() => setError(null)} />}

      <form onSubmit={(e) => void handleSubmit(e)} data-testid="verify-form" noValidate>
        <div className={styles.Field}>
          <label htmlFor="verify-email">Correo electrónico</label>
          <input
            id="verify-email"
            type="email"
            autoComplete="email"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            data-testid="verify-email"
          />
        </div>

        <div className={styles.Field}>
          <label htmlFor="verify-code">Código de acceso</label>
          <input
            id="verify-code"
            type="text"
            inputMode="text"
            autoComplete="one-time-code"
            maxLength={CODE_LENGTH}
            value={code}
            onChange={(e) => setCode(e.target.value.toUpperCase())}
            data-testid="verify-code"
          />
        </div>

        <button
          type="submit"
          className={styles.Submit}
          disabled={submitting}
          data-testid="verify-submit"
        >
          {submitting ? 'Verificando…' : 'Verificar código'}
        </button>
      </form>
    </AuthLayout>
  );
}

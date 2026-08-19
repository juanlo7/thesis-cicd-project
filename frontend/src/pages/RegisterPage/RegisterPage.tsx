import { useState, type SubmitEvent } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { register } from '../../api/auth';
import { toErrorMessage } from '../../api/axios';
import AuthLayout from '../../components/AuthLayout';
import styles from '../../components/AuthLayout.module.css';
import ErrorBanner from '../../components/ErrorBanner';

export default function RegisterPage() {
  const navigate = useNavigate();

  const [userName, setUserName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [confirmation, setConfirmation] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  // The backend applies no Bean Validation, so every check has to happen here.
  function validate(): string | null {
    if (userName.trim() === '' || email.trim() === '' || password === '') {
      setError(null);
      return 'Rellena todos los campos.';
    }
    if (password !== confirmation) {
      return 'Las contraseñas no coinciden.';
    }
    return null;
  }

  async function handleSubmit(event: SubmitEvent<HTMLFormElement>): Promise<void> {
    event.preventDefault();
    const validationError = validate();
    if (validationError) {
      setError(validationError);
      return;
    }
    setError(null);

    setSubmitting(true);
    try {
      await register({ userName: userName.trim(), email: email.trim(), password });
      // Registration issues no tokens: the user must validate the emailed code first.
      void navigate('/verify', { replace: true, state: { email: email.trim() } });
    } catch (caught) {
      setError(toErrorMessage(caught, 'No se ha podido completar el registro.'));
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <AuthLayout
      title="Crea tu cuenta"
      footer={
        <>
          ¿Ya tienes cuenta? <Link to="/login">Inicia sesión</Link>
        </>
      }
    >
      {error && <ErrorBanner message={error} onDismiss={() => setError(null)} />}

      <form onSubmit={(e) => void handleSubmit(e)} data-testid="register-form" noValidate>
        <div className={styles.Field}>
          <label htmlFor="register-name">Nombre completo</label>
          <input
            id="register-name"
            type="text"
            autoComplete="name"
            value={userName}
            onChange={(e) => setUserName(e.target.value)}
            data-testid="register-name"
          />
        </div>

        <div className={styles.Field}>
          <label htmlFor="register-email">Correo electrónico</label>
          <input
            id="register-email"
            type="email"
            autoComplete="email"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            data-testid="register-email"
          />
        </div>

        <div className={styles.Field}>
          <label htmlFor="register-password">Contraseña</label>
          <input
            id="register-password"
            type="password"
            autoComplete="new-password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            data-testid="register-password"
          />
        </div>

        <div className={styles.Field}>
          <label htmlFor="register-password-confirm">Repite la contraseña</label>
          <input
            id="register-password-confirm"
            type="password"
            autoComplete="new-password"
            value={confirmation}
            onChange={(e) => setConfirmation(e.target.value)}
            data-testid="register-password-confirm"
          />
        </div>

        <button
          type="submit"
          className={styles.Submit}
          disabled={submitting}
          data-testid="register-submit"
        >
          {submitting ? 'Registrando…' : 'Registrarse'}
        </button>
      </form>
    </AuthLayout>
  );
}

import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../hooks/useAuth';
import styles from './AppHeader.module.css';
import Button from './Button';
import type { ReactNode } from 'react';

export default function AppHeader({ children }: { children?: ReactNode }) {
  const { session, signOut } = useAuth();
  const navigate = useNavigate();

  function handleSignOut(): void {
    signOut();
    void navigate('/login', { replace: true });
  }

  return (
    <header className={styles.AppHeader}>
      <div className={styles.Left}>
        <Link to="/boards" className={styles.Brand} data-testid="brand-link">
          FlowBoard
        </Link>
        {children}
      </div>

      <div className={styles.Right}>
        <span className={styles.Email} data-testid="session-email">
          {session?.email}
        </span>
        <Button onClick={handleSignOut} data-testid="logout-button">
          Cerrar sesión
        </Button>
      </div>
    </header>
  );
}

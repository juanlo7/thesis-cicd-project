import type { ReactNode } from 'react';
import styles from './AuthLayout.module.css';

interface AuthLayoutProps {
  title: string;
  children: ReactNode;
  footer?: ReactNode;
}

/** Shared frame for the login, register and verify screens. */
export default function AuthLayout({ title, children, footer }: AuthLayoutProps) {
  return (
    <div className={styles.AuthLayout}>
      <section className={styles.Panel}>
        <h1 className={styles.Brand}>FlowBoard</h1>
        <h2 className={styles.Title}>{title}</h2>
        {children}
        {footer && <p className={styles.Footer}>{footer}</p>}
      </section>
    </div>
  );
}

import type { ReactNode } from 'react';
import styles from './Field.module.css';

interface FieldProps {
  label: string;
  htmlFor: string;
  children: ReactNode;
}

/** Label + control pairing, so every input in the app is reachable by its accessible name. */
export default function Field({ label, htmlFor, children }: FieldProps) {
  return (
    <div className={styles.Field}>
      <label className={styles.Label} htmlFor={htmlFor}>
        {label}
      </label>
      {children}
    </div>
  );
}

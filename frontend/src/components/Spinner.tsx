import styles from './Spinner.module.css';

export default function Spinner({ label = 'Cargando…' }: { label?: string }) {
  return (
    <div className={styles.Spinner} role="status" aria-live="polite" data-testid="spinner">
      <span className={styles.Dot} />
      <span className={styles.Dot} />
      <span className={styles.Dot} />
      <span>{label}</span>
    </div>
  );
}

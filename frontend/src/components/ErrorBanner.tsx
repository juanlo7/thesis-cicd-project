import styles from './ErrorBanner.module.css';

interface ErrorBannerProps {
  message: string;
  onDismiss?: () => void;
}

export default function ErrorBanner({ message, onDismiss }: ErrorBannerProps) {
  return (
    <div className={styles.ErrorBanner} role="alert" data-testid="error-banner">
      <p className={styles.Message}>{message}</p>
      {onDismiss && (
        <button
          type="button"
          className={styles.Dismiss}
          onClick={onDismiss}
          aria-label="Cerrar el mensaje de error"
          data-testid="error-banner-dismiss"
        >
          ×
        </button>
      )}
    </div>
  );
}

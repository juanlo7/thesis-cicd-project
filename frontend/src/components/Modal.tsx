import { useEffect, type ReactNode } from 'react';
import styles from './Modal.module.css';

interface ModalProps {
  title: string;
  onClose: () => void;
  children: ReactNode;
  footer?: ReactNode;
  wide?: boolean;
  testId?: string;
}

export default function Modal({
  title,
  onClose,
  children,
  footer,
  wide = false,
  testId = 'modal',
}: ModalProps) {
  useEffect(() => {
    function onKeyDown(event: KeyboardEvent): void {
      if (event.key === 'Escape') {
        onClose();
      }
    }
    document.addEventListener('keydown', onKeyDown);
    return () => {
      document.removeEventListener('keydown', onKeyDown);
    };
  }, [onClose]);

  return (
    <div
      className={styles.Backdrop}
      onClick={(event) => {
        if (event.target === event.currentTarget) {
          onClose();
        }
      }}
    >
      <div
        className={`${styles.Dialog} ${wide ? styles.Wide : ''}`}
        role="dialog"
        aria-modal="true"
        aria-label={title}
        data-testid={testId}
      >
        <header className={styles.Header}>
          <h2 className={styles.Title}>{title}</h2>
          <button
            type="button"
            className={styles.Close}
            onClick={onClose}
            aria-label="Cerrar"
            data-testid={`${testId}-close`}
          >
            ×
          </button>
        </header>

        <div className={styles.Body}>{children}</div>

        {footer && <footer className={styles.Footer}>{footer}</footer>}
      </div>
    </div>
  );
}

import { useState, type SubmitEvent } from 'react';
import Button from '../../../components/Button';
import Field from '../../../components/Field';
import fieldStyles from '../../../components/Field.module.css';
import Modal from '../../../components/Modal';

interface ListFormModalProps {
  busy: boolean;
  onSubmit: (name: string, maxSize: number) => void;
  onClose: () => void;
}

const DEFAULT_MAX_SIZE = 20;

export default function ListFormModal({ busy, onSubmit, onClose }: ListFormModalProps) {
  const [name, setName] = useState('');
  const [maxSize, setMaxSize] = useState(String(DEFAULT_MAX_SIZE));
  const [error, setError] = useState<string | null>(null);

  function handleSubmit(event: SubmitEvent<HTMLFormElement>): void {
    event.preventDefault();

    if (name.trim() === '') {
      setError('Escribe un nombre para la lista.');
      return;
    }
    const parsedMaxSize = Number(maxSize);
    if (!Number.isInteger(parsedMaxSize) || parsedMaxSize < 1) {
      setError('El tamaño máximo debe ser un número entero mayor que cero.');
      return;
    }

    setError(null);
    onSubmit(name.trim(), parsedMaxSize);
  }

  return (
    <Modal title="Nueva lista" onClose={onClose} testId="list-form-modal">
      <form onSubmit={handleSubmit}>
        {error && (
          <p role="alert" style={{ color: 'var(--color-danger)' }} data-testid="list-form-error">
            {error}
          </p>
        )}

        <Field label="Nombre de la lista" htmlFor="list-form-name">
          <input
            id="list-form-name"
            className={fieldStyles.Control}
            value={name}
            onChange={(e) => setName(e.target.value)}
            data-testid="list-form-name"
          />
        </Field>

        <Field label="Tamaño máximo" htmlFor="list-form-max-size">
          <input
            id="list-form-max-size"
            type="number"
            min={1}
            className={fieldStyles.Control}
            value={maxSize}
            onChange={(e) => setMaxSize(e.target.value)}
            data-testid="list-form-max-size"
          />
        </Field>

        <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 10 }}>
          <Button onClick={onClose} data-testid="list-form-cancel">
            Cancelar
          </Button>
          <Button type="submit" variant="primary" disabled={busy} data-testid="list-form-submit">
            {busy ? 'Creando…' : 'Crear lista'}
          </Button>
        </div>
      </form>
    </Modal>
  );
}

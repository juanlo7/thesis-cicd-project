import { useState, type SubmitEvent } from 'react';
import type { CreateBoardRequest } from '../../../api/boards';
import Button from '../../../components/Button';
import Field from '../../../components/Field';
import fieldStyles from '../../../components/Field.module.css';
import Modal from '../../../components/Modal';

interface CreateBoardModalProps {
  busy: boolean;
  onSubmit: (request: CreateBoardRequest) => void;
  onClose: () => void;
}

const DEFAULT_MAX_SIZE = 20;

/**
 * A board is always created with two lists: the working list and the "completed" one, which is
 * undroppable and can never be deleted.
 */
export default function CreateBoardModal({ busy, onSubmit, onClose }: CreateBoardModalProps) {
  const [name, setName] = useState('');
  const [defaultListTitle, setDefaultListTitle] = useState('Por hacer');
  const [defaultListMaxSize, setDefaultListMaxSize] = useState(String(DEFAULT_MAX_SIZE));
  const [finishedListTitle, setFinishedListTitle] = useState('Completadas');
  const [finishedListMaxSize, setFinishedListMaxSize] = useState(String(DEFAULT_MAX_SIZE));
  const [error, setError] = useState<string | null>(null);

  function handleSubmit(event: SubmitEvent<HTMLFormElement>): void {
    event.preventDefault();

    if (name.trim() === '' || defaultListTitle.trim() === '' || finishedListTitle.trim() === '') {
      setError('Rellena el nombre del tablero y el título de las dos listas.');
      return;
    }

    const defaultMax = Number(defaultListMaxSize);
    const finishedMax = Number(finishedListMaxSize);
    if (
      !Number.isInteger(defaultMax) ||
      defaultMax < 1 ||
      !Number.isInteger(finishedMax) ||
      finishedMax < 1
    ) {
      setError('Los tamaños máximos deben ser números enteros mayores que cero.');
      return;
    }

    setError(null);
    onSubmit({
      name: name.trim(),
      defaultListTitle: defaultListTitle.trim(),
      defaultListMaxSize: defaultMax,
      finishedListTitle: finishedListTitle.trim(),
      finishedListMaxSize: finishedMax,
    });
  }

  return (
    <Modal title="Nuevo tablero" onClose={onClose} testId="create-board-modal">
      <form onSubmit={handleSubmit}>
        {error && (
          <p role="alert" style={{ color: 'var(--color-danger)' }} data-testid="create-board-error">
            {error}
          </p>
        )}

        <Field label="Nombre del tablero" htmlFor="create-board-name">
          <input
            id="create-board-name"
            className={fieldStyles.Control}
            value={name}
            onChange={(e) => setName(e.target.value)}
            data-testid="create-board-name"
          />
        </Field>

        <Field label="Título de la lista inicial" htmlFor="create-board-default-title">
          <input
            id="create-board-default-title"
            className={fieldStyles.Control}
            value={defaultListTitle}
            onChange={(e) => setDefaultListTitle(e.target.value)}
            data-testid="create-board-default-title"
          />
        </Field>

        <Field label="Tamaño máximo de la lista inicial" htmlFor="create-board-default-max">
          <input
            id="create-board-default-max"
            type="number"
            min={1}
            className={fieldStyles.Control}
            value={defaultListMaxSize}
            onChange={(e) => setDefaultListMaxSize(e.target.value)}
            data-testid="create-board-default-max"
          />
        </Field>

        <Field label="Título de la lista de completadas" htmlFor="create-board-finished-title">
          <input
            id="create-board-finished-title"
            className={fieldStyles.Control}
            value={finishedListTitle}
            onChange={(e) => setFinishedListTitle(e.target.value)}
            data-testid="create-board-finished-title"
          />
        </Field>

        <Field label="Tamaño máximo de la lista de completadas" htmlFor="create-board-finished-max">
          <input
            id="create-board-finished-max"
            type="number"
            min={1}
            className={fieldStyles.Control}
            value={finishedListMaxSize}
            onChange={(e) => setFinishedListMaxSize(e.target.value)}
            data-testid="create-board-finished-max"
          />
        </Field>

        <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 10 }}>
          <Button onClick={onClose} data-testid="create-board-cancel">
            Cancelar
          </Button>
          <Button type="submit" variant="primary" disabled={busy} data-testid="create-board-submit">
            {busy ? 'Creando…' : 'Crear tablero'}
          </Button>
        </div>
      </form>
    </Modal>
  );
}

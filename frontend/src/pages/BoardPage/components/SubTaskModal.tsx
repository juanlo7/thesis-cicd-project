import { useState, type SubmitEvent } from 'react';
import Button from '../../../components/Button';
import Field from '../../../components/Field';
import fieldStyles from '../../../components/Field.module.css';
import Modal from '../../../components/Modal';
import type { SubTask } from '../../../types/board';

interface SubTaskModalProps {
  subTask: SubTask;
  busy: boolean;
  onSubmit: (name: string, description: string) => void;
  onClose: () => void;
}

export default function SubTaskModal({ subTask, busy, onSubmit, onClose }: SubTaskModalProps) {
  const [name, setName] = useState(subTask.name);
  const [description, setDescription] = useState(subTask.description);

  function handleSubmit(event: SubmitEvent<HTMLFormElement>): void {
    event.preventDefault();
    if (name.trim() !== '') {
      onSubmit(name.trim(), description.trim());
    }
  }

  return (
    <Modal title="Editar subtarea" onClose={onClose} testId="subtask-modal">
      <form onSubmit={handleSubmit}>
        <Field label="Nombre" htmlFor="subtask-modal-name">
          <input
            id="subtask-modal-name"
            className={fieldStyles.Control}
            value={name}
            onChange={(e) => setName(e.target.value)}
            data-testid="subtask-modal-name"
          />
        </Field>

        <Field label="Descripción" htmlFor="subtask-modal-description">
          <textarea
            id="subtask-modal-description"
            className={fieldStyles.Control}
            value={description}
            onChange={(e) => setDescription(e.target.value)}
            data-testid="subtask-modal-description"
          />
        </Field>

        <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 10 }}>
          <Button onClick={onClose} data-testid="subtask-modal-cancel">
            Cancelar
          </Button>
          <Button
            type="submit"
            variant="primary"
            disabled={busy || name.trim() === ''}
            data-testid="subtask-modal-submit"
          >
            {busy ? 'Guardando…' : 'Guardar'}
          </Button>
        </div>
      </form>
    </Modal>
  );
}

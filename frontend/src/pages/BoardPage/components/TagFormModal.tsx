import { useState, type SubmitEvent } from 'react';
import Button from '../../../components/Button';
import Field from '../../../components/Field';
import fieldStyles from '../../../components/Field.module.css';
import Modal from '../../../components/Modal';
import type { Tag } from '../../../types/board';
import { bestContrastingTextColor, isValidHexColor } from '../../../utils/color';

interface TagFormModalProps {
  /** Present when editing; absent when creating. */
  tag?: Tag;
  existingTags: Tag[];
  busy: boolean;
  onSubmit: (name: string, colorHex: string) => void;
  onClose: () => void;
}

const DEFAULT_COLOR = '#3498db';

export default function TagFormModal({
  tag,
  existingTags,
  busy,
  onSubmit,
  onClose,
}: TagFormModalProps) {
  const [name, setName] = useState(tag?.name ?? '');
  const [colorHex, setColorHex] = useState(tag?.colorHex ?? DEFAULT_COLOR);
  const [error, setError] = useState<string | null>(null);

  const editing = tag !== undefined;
  const preview = isValidHexColor(colorHex) ? colorHex : DEFAULT_COLOR;

  function handleSubmit(event: SubmitEvent<HTMLFormElement>): void {
    event.preventDefault();
    const trimmed = name.trim();

    if (trimmed === '') {
      setError('Escribe un nombre para la etiqueta.');
      return;
    }
    if (!isValidHexColor(colorHex)) {
      setError('El color debe estar en formato hexadecimal, por ejemplo #1F8A70.');
      return;
    }
    // The board forbids two tags with the same name; catching it here gives a clearer message.
    const duplicate = existingTags.some(
      (candidate) => candidate.id !== tag?.id && candidate.name === trimmed,
    );
    if (duplicate) {
      setError('Ya existe una etiqueta con ese nombre en este tablero.');
      return;
    }

    setError(null);
    onSubmit(trimmed, colorHex);
  }

  return (
    <Modal
      title={editing ? 'Editar etiqueta' : 'Nueva etiqueta'}
      onClose={onClose}
      testId="tag-form-modal"
    >
      <form onSubmit={handleSubmit}>
        {error && (
          <p role="alert" style={{ color: 'var(--color-danger)' }} data-testid="tag-form-error">
            {error}
          </p>
        )}

        <Field label="Nombre" htmlFor="tag-form-name">
          <input
            id="tag-form-name"
            className={fieldStyles.Control}
            value={name}
            onChange={(e) => setName(e.target.value)}
            data-testid="tag-form-name"
          />
        </Field>

        <Field label="Color (hexadecimal)" htmlFor="tag-form-color">
          <input
            id="tag-form-color"
            className={fieldStyles.Control}
            value={colorHex}
            onChange={(e) => setColorHex(e.target.value)}
            placeholder="#1F8A70"
            data-testid="tag-form-color"
          />
        </Field>

        <p style={{ fontSize: 13, color: 'var(--color-text-muted)' }}>Vista previa:</p>
        <span
          style={{
            display: 'inline-block',
            padding: '3px 10px',
            borderRadius: 10,
            background: preview,
            color: bestContrastingTextColor(preview),
            fontSize: 12,
            fontWeight: 600,
            marginBottom: 16,
          }}
          data-testid="tag-form-preview"
        >
          {name.trim() === '' ? 'Etiqueta' : name.trim()}
        </span>

        <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 10 }}>
          <Button onClick={onClose} data-testid="tag-form-cancel">
            Cancelar
          </Button>
          <Button type="submit" variant="primary" disabled={busy} data-testid="tag-form-submit">
            {busy ? 'Guardando…' : editing ? 'Guardar' : 'Crear etiqueta'}
          </Button>
        </div>
      </form>
    </Modal>
  );
}

import { useState, type SubmitEvent } from 'react';
import Button from '../../../components/Button';
import Field from '../../../components/Field';
import fieldStyles from '../../../components/Field.module.css';
import Modal from '../../../components/Modal';
import type { CardType, Tag } from '../../../types/board';
import TagChip from './TagChip';

export interface NewCardDraft {
  type: CardType;
  name: string;
  description: string;
  /** One item per non-empty line: subtasks for a TASK card, check items for a CHECKLIST. */
  items: string[];
  tagIds: string[];
}

interface CardFormModalProps {
  listTitle: string;
  tags: Tag[];
  busy: boolean;
  onSubmit: (draft: NewCardDraft) => void;
  onClose: () => void;
}

export default function CardFormModal({
  listTitle,
  tags,
  busy,
  onSubmit,
  onClose,
}: CardFormModalProps) {
  const [type, setType] = useState<CardType>('TASK');
  const [name, setName] = useState('');
  const [description, setDescription] = useState('');
  const [itemsText, setItemsText] = useState('');
  const [tagIds, setTagIds] = useState<string[]>([]);
  const [error, setError] = useState<string | null>(null);

  function toggleTag(tagId: string): void {
    setTagIds((current) =>
      current.includes(tagId) ? current.filter((id) => id !== tagId) : [...current, tagId],
    );
  }

  function handleSubmit(event: SubmitEvent<HTMLFormElement>): void {
    event.preventDefault();

    if (name.trim() === '') {
      setError('Escribe un nombre para la tarjeta.');
      return;
    }

    setError(null);
    onSubmit({
      type,
      name: name.trim(),
      description: description.trim(),
      items: itemsText
        .split('\n')
        .map((line) => line.trim())
        .filter((line) => line !== ''),
      tagIds,
    });
  }

  return (
    <Modal title={`Nueva tarjeta en «${listTitle}»`} onClose={onClose} testId="card-form-modal">
      <form onSubmit={handleSubmit}>
        {error && (
          <p role="alert" style={{ color: 'var(--color-danger)' }} data-testid="card-form-error">
            {error}
          </p>
        )}

        <Field label="Tipo de tarjeta" htmlFor="card-form-type">
          <select
            id="card-form-type"
            className={fieldStyles.Control}
            value={type}
            onChange={(e) => setType(e.target.value as CardType)}
            data-testid="card-form-type"
          >
            <option value="TASK">Tarea (con subtareas)</option>
            <option value="CHECKLIST">Checklist (con elementos)</option>
          </select>
        </Field>

        <Field label="Nombre" htmlFor="card-form-name">
          <input
            id="card-form-name"
            className={fieldStyles.Control}
            value={name}
            onChange={(e) => setName(e.target.value)}
            data-testid="card-form-name"
          />
        </Field>

        <Field label="Descripción" htmlFor="card-form-description">
          <textarea
            id="card-form-description"
            className={fieldStyles.Control}
            value={description}
            onChange={(e) => setDescription(e.target.value)}
            data-testid="card-form-description"
          />
        </Field>

        <Field
          label={type === 'TASK' ? 'Subtareas (una por línea)' : 'Elementos (uno por línea)'}
          htmlFor="card-form-items"
        >
          <textarea
            id="card-form-items"
            className={fieldStyles.Control}
            value={itemsText}
            onChange={(e) => setItemsText(e.target.value)}
            data-testid="card-form-items"
          />
        </Field>

        {tags.length > 0 && (
          <fieldset style={{ border: 'none', padding: 0, margin: '0 0 14px' }}>
            <legend style={{ fontSize: 13, color: 'var(--color-text-muted)', padding: 0 }}>
              Etiquetas ({tagIds.length} seleccionadas)
            </legend>
            <div style={{ display: 'flex', flexWrap: 'wrap', gap: 6, marginTop: 6 }}>
              {tags.map((tag) => (
                <TagChip
                  key={tag.id}
                  tag={tag}
                  faded={!tagIds.includes(tag.id)}
                  onClick={() => toggleTag(tag.id)}
                  testId={`card-form-tag-${tag.id}`}
                />
              ))}
            </div>
          </fieldset>
        )}

        <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 10 }}>
          <Button onClick={onClose} data-testid="card-form-cancel">
            Cancelar
          </Button>
          <Button type="submit" variant="primary" disabled={busy} data-testid="card-form-submit">
            {busy ? 'Creando…' : 'Crear tarjeta'}
          </Button>
        </div>
      </form>
    </Modal>
  );
}

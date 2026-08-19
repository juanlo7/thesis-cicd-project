import { useState } from 'react';
import Button from '../../../components/Button';
import Modal from '../../../components/Modal';
import type { Card, Tag } from '../../../types/board';
import TagChip from './TagChip';

interface CardTagsModalProps {
  card: Card;
  tags: Tag[];
  busy: boolean;
  /** Receives the tags to attach and the tags to detach, already diffed. */
  onSubmit: (toAdd: string[], toRemove: string[]) => void;
  onClose: () => void;
}

export default function CardTagsModal({ card, tags, busy, onSubmit, onClose }: CardTagsModalProps) {
  const [selected, setSelected] = useState<string[]>(card.tagIds);

  function toggle(tagId: string): void {
    setSelected((current) =>
      current.includes(tagId) ? current.filter((id) => id !== tagId) : [...current, tagId],
    );
  }

  function handleSubmit(): void {
    // The API has no "set tags" call, so the change is expressed as adds and removes.
    const toAdd = selected.filter((id) => !card.tagIds.includes(id));
    const toRemove = card.tagIds.filter((id) => !selected.includes(id));
    onSubmit(toAdd, toRemove);
  }

  return (
    <Modal title="Etiquetas de la tarjeta" onClose={onClose} testId="card-tags-modal">
      {tags.length === 0 ? (
        <p data-testid="card-tags-empty">Este tablero todavía no tiene etiquetas.</p>
      ) : (
        <>
          <p style={{ marginTop: 0, fontSize: 13, color: 'var(--color-text-muted)' }}>
            {selected.length} seleccionadas
          </p>
          <div style={{ display: 'flex', flexWrap: 'wrap', gap: 6, marginBottom: 18 }}>
            {tags.map((tag) => (
              <TagChip
                key={tag.id}
                tag={tag}
                faded={!selected.includes(tag.id)}
                onClick={() => toggle(tag.id)}
                testId={`card-tags-option-${tag.id}`}
              />
            ))}
          </div>
        </>
      )}

      <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 10 }}>
        <Button onClick={onClose} data-testid="card-tags-cancel">
          Cancelar
        </Button>
        <Button
          variant="primary"
          onClick={handleSubmit}
          disabled={busy || tags.length === 0}
          data-testid="card-tags-submit"
        >
          {busy ? 'Guardando…' : 'Guardar'}
        </Button>
      </div>
    </Modal>
  );
}

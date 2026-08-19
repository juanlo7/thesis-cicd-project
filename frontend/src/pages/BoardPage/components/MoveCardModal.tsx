import { useState } from 'react';
import Button from '../../../components/Button';
import Field from '../../../components/Field';
import fieldStyles from '../../../components/Field.module.css';
import Modal from '../../../components/Modal';
import type { Card, CardList } from '../../../types/board';

interface MoveCardModalProps {
  card: Card;
  sourceList: CardList;
  lists: CardList[];
  busy: boolean;
  onSubmit: (targetListId: string) => void;
  onClose: () => void;
}

/**
 * Explicit destination picker. This is the only way to move a card: no drag and drop, which keeps
 * the flow reliably drivable by the system tests. Dropping into the completed list auto-completes
 * the card, and moving out of it un-completes it — both handled by the backend.
 */
export default function MoveCardModal({
  card,
  sourceList,
  lists,
  busy,
  onSubmit,
  onClose,
}: MoveCardModalProps) {
  const destinations = lists.filter((list) => list.id !== sourceList.id);
  const [targetListId, setTargetListId] = useState(destinations[0]?.id ?? '');

  return (
    <Modal title={`Mover «${card.name}»`} onClose={onClose} testId="move-card-modal">
      <p style={{ marginTop: 0, color: 'var(--color-text-muted)', fontSize: 13 }}>
        Actualmente en <strong>{sourceList.title}</strong>.
      </p>

      {destinations.length === 0 ? (
        <p data-testid="move-card-no-destination">No hay otra lista a la que mover la tarjeta.</p>
      ) : (
        <Field label="Lista de destino" htmlFor="move-card-target">
          <select
            id="move-card-target"
            className={fieldStyles.Control}
            value={targetListId}
            onChange={(e) => setTargetListId(e.target.value)}
            data-testid="move-card-target"
          >
            {destinations.map((list) => (
              <option key={list.id} value={list.id} data-testid={`move-card-target-${list.id}`}>
                {list.title}
                {list.undroppable ? ' (completa la tarjeta)' : ''}
              </option>
            ))}
          </select>
        </Field>
      )}

      <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 10 }}>
        <Button onClick={onClose} data-testid="move-card-cancel">
          Cancelar
        </Button>
        <Button
          variant="primary"
          disabled={busy || targetListId === ''}
          onClick={() => onSubmit(targetListId)}
          data-testid="move-card-submit"
        >
          {busy ? 'Moviendo…' : 'Mover'}
        </Button>
      </div>
    </Modal>
  );
}

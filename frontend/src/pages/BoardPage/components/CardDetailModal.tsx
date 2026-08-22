import { useState } from 'react';
import Button from '../../../components/Button';
import fieldStyles from '../../../components/Field.module.css';
import Modal from '../../../components/Modal';
import type { Card, CardList, Tag } from '../../../types/board';
import styles from './CardDetailModal.module.css';
import TagChip from './TagChip';

export interface CardDetailActions {
  onRename: () => void;
  onEditDescription: () => void;
  onDelete: () => void;
  onMove: () => void;
  onToggleComplete: () => void;
  onManageTags: () => void;
  onAddSubTask: (name: string, description: string) => void;
  onEditSubTask: (subTaskId: string) => void;
  onToggleSubTask: (subTaskId: string, completed: boolean) => void;
  onRemoveSubTask: (subTaskId: string) => void;
  onAddCheckItem: (name: string) => void;
  onToggleCheckItem: (checkItemId: string, checked: boolean) => void;
  onRemoveCheckItem: (checkItemId: string) => void;
}

interface CardDetailModalProps {
  card: Card;
  list: CardList;
  tags: Tag[];
  canEdit: boolean;
  canMove: boolean;
  busy: boolean;
  actions: CardDetailActions;
  onClose: () => void;
}

export default function CardDetailModal({
  card,
  list,
  tags,
  canEdit,
  canMove,
  busy,
  actions,
  onClose,
}: CardDetailModalProps) {
  const [newItemName, setNewItemName] = useState('');
  const [newItemDescription, setNewItemDescription] = useState('');

  const cardTags = tags.filter((tag) => card.tagIds.includes(tag.id));
  const isTask = card.type === 'TASK';

  function submitNewItem(): void {
    const name = newItemName.trim();
    if (name === '') {
      return;
    }
    if (isTask) {
      actions.onAddSubTask(name, newItemDescription.trim());
    } else {
      actions.onAddCheckItem(name);
    }
    setNewItemName('');
    setNewItemDescription('');
  }

  return (
    <Modal title={card.name} onClose={onClose} wide testId="card-detail-modal">
      <div className={styles.Meta}>
        <span className={`${styles.Badge} ${styles.type}`} data-testid="card-detail-type">
          {isTask ? 'TAREA' : 'CHECKLIST'}
        </span>
        <span
          className={`${styles.Badge} ${card.completed ? styles.done : styles.pending}`}
          data-testid="card-detail-state"
        >
          {card.completed ? 'PENDIENTE' : 'COMPLETADA'}
        </span>
        <span style={{ fontSize: 12, color: 'var(--color-text-muted)' }}>en {list.title}</span>
      </div>

      <section className={styles.Section}>
        <h3 className={styles.SectionTitle}>Descripción</h3>
        <p className={styles.Description} data-testid="card-detail-description">
          {card.description.trim() === '' ? '(sin descripción)' : card.description}
        </p>
      </section>

      <section className={styles.Section}>
        <h3 className={styles.SectionTitle}>Etiquetas</h3>
        <div className={styles.Tags}>
          {cardTags.length === 0 ? (
            <p className={styles.Empty}>Sin etiquetas</p>
          ) : (
            cardTags.map((tag) => (
              <TagChip key={tag.id} tag={tag} testId={`card-detail-tag-${tag.id}`} />
            ))
          )}
        </div>
        <div style={{ marginTop: 8 }}>
          <Button
            onClick={actions.onManageTags}
            disabled={!canEdit || busy}
            data-testid="card-detail-manage-tags"
          >
            Gestionar etiquetas
          </Button>
        </div>
      </section>

      <section className={styles.Section}>
        <h3 className={styles.SectionTitle}>{isTask ? 'Subtareas' : 'Elementos'}</h3>

        {isTask ? (
          card.subTasks.length === 0 ? (
            <p className={styles.Empty}>Todavía no hay subtareas.</p>
          ) : (
            card.subTasks.map((subTask) => (
              <div key={subTask.id} className={styles.Item} data-testid={`subtask-${subTask.id}`}>
                <input
                  type="checkbox"
                  checked={subTask.completed}
                  disabled={!canEdit || busy}
                  onChange={() => actions.onToggleSubTask(subTask.id, !subTask.completed)}
                  aria-label={`Marcar la subtarea ${subTask.name}`}
                  data-testid={`subtask-toggle-${subTask.id}`}
                />
                <div className={styles.ItemBody}>
                  <p className={`${styles.ItemName} ${subTask.completed ? styles.ItemDone : ''}`}>
                    {subTask.name}
                  </p>
                  {subTask.description.trim() !== '' && (
                    <p className={styles.ItemDescription}>{subTask.description}</p>
                  )}
                </div>
                <div className={styles.ItemActions}>
                  <Button
                    variant="ghost"
                    onClick={() => actions.onEditSubTask(subTask.id)}
                    disabled={!canEdit || busy}
                    data-testid={`subtask-edit-${subTask.id}`}
                  >
                    Editar
                  </Button>
                  <Button
                    variant="ghost"
                    onClick={() => actions.onRemoveSubTask(subTask.id)}
                    disabled={!canEdit || busy}
                    data-testid={`subtask-remove-${subTask.id}`}
                  >
                    Eliminar
                  </Button>
                </div>
              </div>
            ))
          )
        ) : card.checkItems.length === 0 ? (
          <p className={styles.Empty}>Todavía no hay elementos.</p>
        ) : (
          card.checkItems.map((item) => (
            <div key={item.id} className={styles.Item} data-testid={`checkitem-${item.id}`}>
              <input
                type="checkbox"
                checked={item.checked}
                disabled={!canEdit || busy}
                onChange={() => actions.onToggleCheckItem(item.id, !item.checked)}
                aria-label={`Marcar el elemento ${item.name}`}
                data-testid={`checkitem-toggle-${item.id}`}
              />
              <div className={styles.ItemBody}>
                <p className={`${styles.ItemName} ${item.checked ? styles.ItemDone : ''}`}>
                  {item.name}
                </p>
              </div>
              <div className={styles.ItemActions}>
                <Button
                  variant="ghost"
                  onClick={() => actions.onRemoveCheckItem(item.id)}
                  disabled={!canEdit || busy}
                  data-testid={`checkitem-remove-${item.id}`}
                >
                  Eliminar
                </Button>
              </div>
            </div>
          ))
        )}

        {canEdit && (
          <div className={styles.AddRow}>
            <input
              className={fieldStyles.Control}
              placeholder={isTask ? 'Nueva subtarea' : 'Nuevo elemento'}
              value={newItemName}
              onChange={(e) => setNewItemName(e.target.value)}
              aria-label={isTask ? 'Nombre de la nueva subtarea' : 'Nombre del nuevo elemento'}
              data-testid="card-detail-new-item-name"
            />
            {isTask && (
              <input
                className={fieldStyles.Control}
                placeholder="Detalle (opcional)"
                value={newItemDescription}
                onChange={(e) => setNewItemDescription(e.target.value)}
                aria-label="Detalle de la nueva subtarea"
                data-testid="card-detail-new-item-description"
              />
            )}
            <Button
              variant="primary"
              onClick={submitNewItem}
              disabled={busy || newItemName.trim() === ''}
              data-testid="card-detail-add-item"
            >
              Añadir
            </Button>
          </div>
        )}
      </section>

      <section className={styles.Section}>
        <h3 className={styles.SectionTitle}>Acciones</h3>
        <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8 }}>
          <Button
            onClick={actions.onRename}
            disabled={!canEdit || busy}
            data-testid="card-detail-rename"
          >
            Renombrar
          </Button>
          <Button
            onClick={actions.onEditDescription}
            disabled={!canEdit || busy}
            data-testid="card-detail-edit-description"
          >
            Editar descripción
          </Button>
          <Button
            onClick={actions.onMove}
            disabled={!canMove || busy}
            data-testid="card-detail-move"
          >
            Mover
          </Button>
          <Button
            onClick={actions.onToggleComplete}
            disabled={!canEdit || busy}
            data-testid="card-detail-toggle-complete"
          >
            {card.completed ? 'Marcar como pendiente' : 'Completar'}
          </Button>
          <Button
            variant="danger"
            onClick={actions.onDelete}
            disabled={!canEdit || busy}
            data-testid="card-detail-delete"
          >
            Eliminar tarjeta
          </Button>
        </div>
      </section>
    </Modal>
  );
}

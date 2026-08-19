import Button from '../../../components/Button';
import type { Card, CardList, Tag } from '../../../types/board';
import styles from './CardItem.module.css';
import TagChip from './TagChip';

interface CardItemProps {
  card: Card;
  list: CardList;
  tags: Tag[];
  canMove: boolean;
  busy: boolean;
  onOpen: () => void;
  onMove: () => void;
}

/** Short "3/5" style progress for whichever kind of item the card holds. */
function progressOf(card: Card): string | null {
  if (card.type === 'TASK') {
    if (card.subTasks.length === 0) {
      return null;
    }
    const done = card.subTasks.filter((subTask) => subTask.completed).length;
    return `Subtareas: ${String(done)}/${String(card.subTasks.length)}`;
  }
  if (card.checkItems.length === 0) {
    return null;
  }
  const done = card.checkItems.filter((item) => item.checked).length;
  return `Items: ${String(done)}/${String(card.checkItems.length)}`;
}

export default function CardItem({
  card,
  list,
  tags,
  canMove,
  busy,
  onOpen,
  onMove,
}: CardItemProps) {
  const cardTags = tags.filter((tag) => card.tagIds.includes(tag.id));
  const progress = progressOf(card);

  return (
    <article className={styles.CardItem} data-testid={`card-${card.id}`}>
      <button
        type="button"
        className={styles.Open}
        onClick={onOpen}
        aria-label={`Abrir la tarjeta ${card.name}`}
        data-testid={`card-open-${card.id}`}
      >
        <div className={styles.Head}>
          <h4 className={`${styles.Name} ${card.completed ? styles.Completed : ''}`}>
            {card.name}
          </h4>
          <span className={styles.Type} data-testid={`card-type-${card.id}`}>
            {card.type === 'TASK' ? 'TAREA' : 'CHECKLIST'}
          </span>
        </div>

        <p className={styles.Description}>
          {card.description.trim() === '' ? '(sin descripción)' : card.description}
        </p>

        {progress && <p className={styles.Progress}>{progress}</p>}
      </button>

      {cardTags.length > 0 && (
        <div className={styles.Tags}>
          {cardTags.map((tag) => (
            <TagChip key={tag.id} tag={tag} testId={`card-${card.id}-tag-${tag.id}`} />
          ))}
        </div>
      )}

      <div className={styles.Actions}>
        <Button
          variant="ghost"
          onClick={onMove}
          disabled={!canMove || busy}
          title={list.undroppable ? 'Mover fuera de completadas' : 'Mover a otra lista'}
          data-testid={`card-move-button-${card.id}`}
        >
          Mover
        </Button>
      </div>
    </article>
  );
}

import Button from '../../../components/Button';
import type { Card, CardList, Tag } from '../../../types/board';
import CardItem from './CardItem';
import styles from './ListColumn.module.css';

interface ListColumnProps {
  list: CardList;
  /** Cards to render; may be a subset of `list.cards` when a tag filter is active. */
  cards: Card[];
  tags: Tag[];
  index: number;
  listCount: number;
  canEdit: boolean;
  canMove: boolean;
  busy: boolean;
  onRename: () => void;
  onRemove: () => void;
  onMove: (targetIndex: number) => void;
  onAddCard: () => void;
  onOpenCard: (card: Card) => void;
  onMoveCard: (card: Card) => void;
}

export default function ListColumn({
  list,
  cards,
  tags,
  index,
  listCount,
  canEdit,
  canMove,
  busy,
  onRename,
  onRemove,
  onMove,
  onAddCard,
  onOpenCard,
  onMoveCard,
}: ListColumnProps) {
  const capacity = list.maxSize === null ? '∞' : String(list.maxSize);
  const full = list.maxSize !== null && list.cards.length >= list.maxSize;

  return (
    <section className={styles.ListColumn} data-testid={`list-column-${list.id}`}>
      <header className={styles.Header}>
        <h3 className={styles.Title} data-testid={`list-title-${list.id}`}>
          {list.title}
        </h3>

        <span
          className={`${styles.Badge} ${list.undroppable ? styles.done : ''}`}
          data-testid={`list-badge-${list.id}`}
        >
          {list.undroppable ? 'COMPLETADAS' : 'LISTA'}
        </span>

        <div className={styles.Arrows}>
          <button
            type="button"
            className={styles.Arrow}
            onClick={() => onMove(index - 1)}
            disabled={!canEdit || busy || index === 0}
            aria-label={`Mover la lista ${list.title} a la izquierda`}
            data-testid={`list-move-left-${list.id}`}
          >
            ←
          </button>
          <button
            type="button"
            className={styles.Arrow}
            onClick={() => onMove(index + 1)}
            disabled={!canEdit || busy || index === listCount - 1}
            aria-label={`Mover la lista ${list.title} a la derecha`}
            data-testid={`list-move-right-${list.id}`}
          >
            →
          </button>
        </div>
      </header>

      <p className={styles.Summary} data-testid={`list-summary-${list.id}`}>
        Tarjetas: {list.cards.length} · Máximo: {capacity}
      </p>

      <div className={styles.Cards}>
        {cards.length === 0 ? (
          <p className={styles.Empty}>Sin tarjetas</p>
        ) : (
          cards.map((card) => (
            <CardItem
              key={card.id}
              card={card}
              list={list}
              tags={tags}
              canMove={canMove}
              busy={busy}
              onOpen={() => onOpenCard(card)}
              onMove={() => onMoveCard(card)}
            />
          ))
        )}
      </div>

      <footer className={styles.Footer}>
        <Button
          onClick={onAddCard}
          disabled={!canEdit || busy || full}
          title={full ? 'La lista ha alcanzado su tamaño máximo' : undefined}
          data-testid={`add-card-button-${list.id}`}
        >
          + Tarjeta
        </Button>
        <Button
          variant="ghost"
          onClick={onRename}
          disabled={!canEdit || busy}
          data-testid={`list-rename-${list.id}`}
        >
          Renombrar
        </Button>
        {/* The completed list is a board invariant and can never be deleted. */}
        <Button
          variant="ghost"
          onClick={onRemove}
          disabled={!canEdit || busy || list.undroppable}
          title={list.undroppable ? 'La lista de completadas no se puede eliminar' : undefined}
          data-testid={`list-remove-${list.id}`}
        >
          Eliminar
        </Button>
      </footer>
    </section>
  );
}

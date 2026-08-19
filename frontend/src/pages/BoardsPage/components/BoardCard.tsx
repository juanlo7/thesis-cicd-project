import { useNavigate } from 'react-router-dom';
import type { Board } from '../../../types/board';
import styles from './BoardCard.module.css';

export default function BoardCard({ board }: { board: Board }) {
  const navigate = useNavigate();
  const locked = board.state === 'LOCKED';

  return (
    <button
      type="button"
      className={styles.BoardCard}
      onClick={() => void navigate(`/boards/${board.id}`)}
      data-testid={`board-card-${board.id}`}
      aria-label={`Abrir el tablero ${board.name}`}
    >
      <div className={styles.Head}>
        <h2 className={styles.Name}>{board.name}</h2>
        <span
          className={`${styles.State} ${locked ? styles.locked : styles.active}`}
          data-testid={`board-state-${board.id}`}
        >
          {locked ? 'BLOQUEADO' : 'ACTIVO'}
        </span>
      </div>

      <p className={styles.Counters}>
        {board.lists.length} listas · {board.members.length} miembros · {board.tags.length}{' '}
        etiquetas
      </p>
    </button>
  );
}

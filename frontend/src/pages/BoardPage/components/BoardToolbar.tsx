import { useNavigate } from 'react-router-dom';
import Button from '../../../components/Button';
import type { Board, BoardRole } from '../../../types/board';
import styles from './BoardToolbar.module.css';

interface BoardToolbarProps {
  board: Board;
  role: BoardRole | undefined;
  canEdit: boolean;
  canWrite: boolean;
  owner: boolean;
  busy: boolean;
  onRename: () => void;
  onToggleLock: () => void;
  onDelete: () => void;
  onRefresh: () => void;
}

const ROLE_LABEL: Record<BoardRole, string> = {
  OWNER: 'Propietario',
  WRITER: 'Editor',
  READER: 'Lector',
};

export default function BoardToolbar({
  board,
  role,
  canEdit,
  canWrite,
  owner,
  busy,
  onRename,
  onToggleLock,
  onDelete,
  onRefresh,
}: BoardToolbarProps) {
  const navigate = useNavigate();
  const locked = board.state === 'LOCKED';

  return (
    <div className={styles.BoardToolbar}>
      <Button onClick={() => void navigate('/boards')} data-testid="back-to-boards">
        ← Volver
      </Button>

      <h1 className={styles.Name} data-testid="board-title">
        {board.name}
      </h1>

      <span
        className={`${styles.State} ${locked ? styles.locked : styles.active}`}
        data-testid="board-state"
      >
        {locked ? 'BLOQUEADO' : 'ACTIVO'}
      </span>

      {role && (
        <span className={styles.Role} data-testid="board-role">
          {ROLE_LABEL[role]}
        </span>
      )}

      <span className={styles.Spacer} />

      <Button onClick={onRefresh} disabled={busy} data-testid="board-refresh">
        Refrescar
      </Button>

      {/* Renaming is content editing, so a locked board disables it. Locking itself is not. */}
      <Button onClick={onRename} disabled={!canEdit || busy} data-testid="board-rename">
        Renombrar
      </Button>

      {/* Locking needs write permission, not ownership, and stays available while locked. */}
      <Button onClick={onToggleLock} disabled={busy || !canWrite} data-testid="board-toggle-lock">
        {locked ? 'Desbloquear' : 'Bloquear'}
      </Button>

      <Button
        variant="danger"
        onClick={onDelete}
        disabled={busy || !owner}
        data-testid="board-delete"
      >
        Eliminar
      </Button>
    </div>
  );
}

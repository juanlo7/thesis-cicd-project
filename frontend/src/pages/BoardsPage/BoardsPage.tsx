import { useCallback, useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { toErrorMessage } from '../../api/axios';
import { createBoard, getBoards, joinBoard, type CreateBoardRequest } from '../../api/boards';
import AppHeader from '../../components/AppHeader';
import Button from '../../components/Button';
import ErrorBanner from '../../components/ErrorBanner';
import Spinner from '../../components/Spinner';
import TextPromptDialog from '../../components/TextPromptDialog';
import type { Board } from '../../types/board';
import styles from './BoardsPage.module.css';
import BoardCard from './components/BoardCard';
import CreateBoardModal from './components/CreateBoardModal';

type Dialog = 'none' | 'create' | 'join';

export default function BoardsPage() {
  const navigate = useNavigate();

  const [boards, setBoards] = useState<Board[]>([]);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [dialog, setDialog] = useState<Dialog>('none');

  const load = useCallback(async (): Promise<void> => {
    setLoading(true);
    try {
      setBoards(await getBoards());
      setError(null);
    } catch (caught) {
      setError(toErrorMessage(caught, 'No se han podido cargar tus tableros.'));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void load();
  }, [load]);

  async function handleCreate(request: CreateBoardRequest): Promise<void> {
    setBusy(true);
    try {
      const created = await createBoard(request);
      setDialog('none');
      void navigate(`/boards/${created.id}`);
    } catch (caught) {
      setError(toErrorMessage(caught, 'No se ha podido crear el tablero.'));
    } finally {
      setBusy(false);
    }
  }

  async function handleJoin(code: string): Promise<void> {
    setBusy(true);
    try {
      const joined = await joinBoard(code);
      setDialog('none');
      void navigate(`/boards/${joined.id}`);
    } catch (caught) {
      setError(toErrorMessage(caught, 'No se ha podido unir al tablero. Revisa el código.'));
    } finally {
      setBusy(false);
    }
  }

  return (
    <>
      <AppHeader />

      <main className={styles.Content} data-testid="boards-page">
        <div className={styles.Toolbar}>
          <h1 className={styles.Title}>Tus tableros</h1>
          <div className={styles.Actions}>
            <Button onClick={() => setDialog('join')} data-testid="join-board-button">
              Unirse a un tablero
            </Button>
            <Button
              variant="primary"
              onClick={() => setDialog('create')}
              data-testid="create-board-button"
            >
              Nuevo tablero
            </Button>
          </div>
        </div>

        {error && <ErrorBanner message={error} onDismiss={() => setError(null)} />}

        {loading ? (
          <Spinner label="Cargando tableros…" />
        ) : boards.length === 0 ? (
          <p className={styles.Empty} data-testid="boards-empty">
            Todavía no perteneces a ningún tablero. Crea uno o únete con un código.
          </p>
        ) : (
          <div className={styles.Grid} data-testid="boards-grid">
            {boards.map((board) => (
              <BoardCard key={board.id} board={board} />
            ))}
          </div>
        )}
      </main>

      {dialog === 'create' && (
        <CreateBoardModal
          busy={busy}
          onSubmit={(request) => void handleCreate(request)}
          onClose={() => setDialog('none')}
        />
      )}

      {dialog === 'join' && (
        <TextPromptDialog
          title="Unirse a un tablero"
          label="Código de invitación del tablero"
          placeholder="Identificador del tablero"
          submitLabel="Unirse"
          busy={busy}
          onSubmit={(code) => void handleJoin(code)}
          onCancel={() => setDialog('none')}
        />
      )}
    </>
  );
}

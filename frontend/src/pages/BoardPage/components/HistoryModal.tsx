import { useCallback, useEffect, useState } from 'react';
import { toErrorMessage } from '../../../api/axios';
import { getBoardHistory, type HistoryOrder } from '../../../api/history';
import Button from '../../../components/Button';
import ErrorBanner from '../../../components/ErrorBanner';
import fieldStyles from '../../../components/Field.module.css';
import Modal from '../../../components/Modal';
import Spinner from '../../../components/Spinner';
import type { HistoryPage } from '../../../types/history';
import { formatDateTime } from '../../../utils/dates';
import styles from './SidePanel.module.css';

const PAGE_SIZE = 25;

export default function HistoryModal({
  boardId,
  onClose,
}: {
  boardId: string;
  onClose: () => void;
}) {
  const [page, setPage] = useState(0);
  const [order, setOrder] = useState<HistoryOrder>('desc');
  const [data, setData] = useState<HistoryPage | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(async (): Promise<void> => {
    setLoading(true);
    try {
      setData(await getBoardHistory(boardId, page, PAGE_SIZE, order));
      setError(null);
    } catch (caught) {
      setError(toErrorMessage(caught, 'No se ha podido cargar el historial.'));
    } finally {
      setLoading(false);
    }
  }, [boardId, page, order]);

  useEffect(() => {
    void load();
  }, [load]);

  const totalPages = data?.totalPages ?? 0;
  const firstShown = data && data.items.length > 0 ? data.page * data.size + 1 : 0;
  const lastShown = data ? data.page * data.size + data.items.length : 0;

  return (
    <Modal title="Historial del tablero" onClose={onClose} wide testId="history-modal">
      {error && <ErrorBanner message={error} onDismiss={() => setError(null)} />}

      <div style={{ display: 'flex', alignItems: 'center', gap: 10, marginBottom: 14 }}>
        <label htmlFor="history-order" style={{ fontSize: 13, color: 'var(--color-text-muted)' }}>
          Orden
        </label>
        <select
          id="history-order"
          className={fieldStyles.Control}
          style={{ width: 'auto' }}
          value={order}
          onChange={(e) => {
            setOrder(e.target.value as HistoryOrder);
            setPage(0);
          }}
          data-testid="history-order"
        >
          <option value="desc">Más reciente primero</option>
          <option value="asc">Más antiguo primero</option>
        </select>

        {data && (
          <span
            style={{ fontSize: 13, color: 'var(--color-text-muted)' }}
            data-testid="history-count"
          >
            Mostrando {firstShown}–{lastShown} de {data.totalElements}
          </span>
        )}
      </div>

      {loading ? (
        <Spinner label="Cargando historial…" />
      ) : !data || data.items.length === 0 ? (
        <p data-testid="history-empty">No hay entradas en el historial.</p>
      ) : (
        data.items.map((entry) => (
          <div
            key={entry.entryId}
            className={styles.HistoryEntry}
            data-testid={`history-entry-${entry.entryId}`}
          >
            <p className={styles.HistoryDescription}>{entry.description}</p>
            <p className={styles.HistoryMeta}>
              {entry.eventType} · {entry.executedByName ?? 'Desconocido'}
              {entry.executedByEmail ? ` (${entry.executedByEmail})` : ''} ·{' '}
              {formatDateTime(entry.occurredAt)}
            </p>
          </div>
        ))
      )}

      <div style={{ display: 'flex', alignItems: 'center', gap: 8, marginTop: 16 }}>
        <Button
          onClick={() => setPage(0)}
          disabled={loading || page === 0}
          data-testid="history-first-page"
        >
          « Primera
        </Button>
        <Button
          onClick={() => setPage((current) => Math.max(0, current - 1))}
          disabled={loading || page === 0}
          data-testid="history-previous-page"
        >
          ‹ Anterior
        </Button>
        <span style={{ fontSize: 13, color: 'var(--color-text-muted)' }} data-testid="history-page">
          Página {totalPages === 0 ? 0 : page + 1} de {totalPages}
        </span>
        <Button
          onClick={() => setPage((current) => current + 1)}
          disabled={loading || page + 1 >= totalPages}
          data-testid="history-next-page"
        >
          Siguiente ›
        </Button>
        <Button
          onClick={() => setPage(Math.max(0, totalPages - 1))}
          disabled={loading || page + 1 >= totalPages}
          data-testid="history-last-page"
        >
          Última »
        </Button>
      </div>
    </Modal>
  );
}

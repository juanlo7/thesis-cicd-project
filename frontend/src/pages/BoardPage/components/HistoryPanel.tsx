import Button from '../../../components/Button';
import type { HistoryEntry } from '../../../types/history';
import { formatDateTime } from '../../../utils/dates';
import styles from './SidePanel.module.css';

interface HistoryPanelProps {
  entries: HistoryEntry[];
  loading: boolean;
  onOpenAll: () => void;
}

export default function HistoryPanel({ entries, loading, onOpenAll }: HistoryPanelProps) {
  return (
    <section className={styles.Section} data-testid="history-panel">
      <div className={styles.SectionHead}>
        <h3 className={styles.SectionTitle}>Historial</h3>
        <Button variant="ghost" onClick={onOpenAll} data-testid="history-open-all">
          Ver todo
        </Button>
      </div>

      {loading ? (
        <p className={styles.Empty}>Cargando historial…</p>
      ) : entries.length === 0 ? (
        <p className={styles.Empty}>Todavía no hay actividad.</p>
      ) : (
        entries.map((entry) => (
          <div
            key={entry.entryId}
            className={styles.HistoryEntry}
            data-testid={`history-entry-${entry.entryId}`}
          >
            <p className={styles.HistoryDescription}>{entry.description}</p>
            <p className={styles.HistoryMeta}>
              {entry.executedByName ?? 'Desconocido'} · {formatDateTime(entry.occurredAt)}
            </p>
          </div>
        ))
      )}
    </section>
  );
}

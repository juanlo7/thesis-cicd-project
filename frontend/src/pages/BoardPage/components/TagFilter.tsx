import Button from '../../../components/Button';
import type { Tag } from '../../../types/board';
import styles from './SidePanel.module.css';

interface TagFilterProps {
  tags: Tag[];
  selectedTagId: string | null;
  busy: boolean;
  onChange: (tagId: string | null) => void;
}

/**
 * Filtering is done server-side (`GET /tags/{id}/cards`), so the selection is kept here and the
 * board page re-queries whenever it changes.
 */
export default function TagFilter({ tags, selectedTagId, busy, onChange }: TagFilterProps) {
  return (
    <section className={styles.Section} data-testid="tag-filter-panel">
      <div className={styles.SectionHead}>
        <h3 className={styles.SectionTitle}>Filtrar por etiqueta</h3>
        {selectedTagId !== null && (
          <Button variant="ghost" onClick={() => onChange(null)} data-testid="tag-filter-clear">
            Limpiar
          </Button>
        )}
      </div>

      <select
        className={styles.Filter}
        value={selectedTagId ?? ''}
        disabled={busy || tags.length === 0}
        onChange={(e) => onChange(e.target.value === '' ? null : e.target.value)}
        aria-label="Filtrar las tarjetas por etiqueta"
        data-testid="tag-filter"
      >
        <option value="">Todas las etiquetas</option>
        {tags.map((tag) => (
          <option key={tag.id} value={tag.id}>
            {tag.name}
          </option>
        ))}
      </select>
    </section>
  );
}

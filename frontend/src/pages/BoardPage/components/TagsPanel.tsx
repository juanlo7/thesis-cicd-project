import Button from '../../../components/Button';
import type { Tag } from '../../../types/board';
import styles from './SidePanel.module.css';
import TagChip from './TagChip';

interface TagsPanelProps {
  tags: Tag[];
  canEdit: boolean;
  busy: boolean;
  onCreate: () => void;
  onEdit: (tag: Tag) => void;
  onRemove: (tag: Tag) => void;
}

export default function TagsPanel({
  tags,
  canEdit,
  busy,
  onCreate,
  onEdit,
  onRemove,
}: TagsPanelProps) {
  return (
    <section className={styles.Section} data-testid="tags-panel">
      <div className={styles.SectionHead}>
        <h3 className={styles.SectionTitle}>Etiquetas</h3>
        <Button
          variant="ghost"
          onClick={onCreate}
          disabled={!canEdit || busy}
          aria-label="Crear una etiqueta"
          data-testid="create-tag-button"
        >
          +
        </Button>
      </div>

      {tags.length === 0 ? (
        <p className={styles.Empty}>Sin etiquetas todavía.</p>
      ) : (
        tags.map((tag) => (
          <div key={tag.id} className={styles.Row} data-testid={`tag-${tag.id}`}>
            <div className={styles.RowBody}>
              <TagChip tag={tag} testId={`tag-chip-${tag.id}`} />
            </div>
            <div className={styles.Actions}>
              <Button
                variant="ghost"
                onClick={() => onEdit(tag)}
                disabled={!canEdit || busy}
                data-testid={`tag-edit-${tag.id}`}
              >
                Editar
              </Button>
              <Button
                variant="ghost"
                onClick={() => onRemove(tag)}
                disabled={!canEdit || busy}
                data-testid={`tag-remove-${tag.id}`}
              >
                Eliminar
              </Button>
            </div>
          </div>
        ))
      )}
    </section>
  );
}

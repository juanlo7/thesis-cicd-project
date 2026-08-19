import type { Tag } from '../../../types/board';
import { bestContrastingTextColor } from '../../../utils/color';
import styles from './TagChip.module.css';

interface TagChipProps {
  tag: Tag;
  faded?: boolean;
  onClick?: () => void;
  testId?: string;
}

export default function TagChip({ tag, faded = false, onClick, testId }: TagChipProps) {
  const style = {
    background: tag.colorHex,
    color: bestContrastingTextColor(tag.colorHex),
    opacity: faded ? 0.35 : 1,
  };

  if (!onClick) {
    return (
      <span className={styles.TagChip} style={style} data-testid={testId}>
        {tag.name}
      </span>
    );
  }

  return (
    <button
      type="button"
      className={`${styles.TagChip} ${styles.Clickable}`}
      style={style}
      onClick={onClick}
      aria-pressed={!faded}
      data-testid={testId}
    >
      {tag.name}
    </button>
  );
}

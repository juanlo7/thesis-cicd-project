import { useState, type SubmitEvent } from 'react';
import Button from './Button';
import Field from './Field';
import fieldStyles from './Field.module.css';
import Modal from './Modal';

interface TextPromptDialogProps {
  title: string;
  label: string;
  initialValue?: string;
  submitLabel?: string;
  placeholder?: string;
  busy?: boolean;
  onSubmit: (value: string) => void;
  onCancel: () => void;
}

/** Single-input prompt, used for renaming things and for entering a join code. */
export default function TextPromptDialog({
  title,
  label,
  initialValue = '',
  submitLabel = 'Guardar',
  placeholder,
  busy = false,
  onSubmit,
  onCancel,
}: TextPromptDialogProps) {
  const [value, setValue] = useState(initialValue);
  const trimmed = value.trim();

  function handleSubmit(event: SubmitEvent<HTMLFormElement>): void {
    event.preventDefault();
    if (trimmed !== '') {
      onSubmit(trimmed);
    }
  }

  return (
    <Modal title={title} onClose={onCancel} testId="text-prompt-dialog">
      <form onSubmit={handleSubmit}>
        <Field label={label} htmlFor="text-prompt-input">
          <input
            id="text-prompt-input"
            className={fieldStyles.Control}
            value={value}
            placeholder={placeholder}
            onChange={(e) => setValue(e.target.value)}
            data-testid="text-prompt-input"
          />
        </Field>

        <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 10 }}>
          <Button onClick={onCancel} data-testid="text-prompt-cancel">
            Cancelar
          </Button>
          <Button
            type="submit"
            variant="primary"
            disabled={busy || trimmed === ''}
            data-testid="text-prompt-submit"
          >
            {busy ? 'Guardando…' : submitLabel}
          </Button>
        </div>
      </form>
    </Modal>
  );
}

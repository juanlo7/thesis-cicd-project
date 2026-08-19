import { useState } from 'react';
import Button from '../../../components/Button';
import Field from '../../../components/Field';
import fieldStyles from '../../../components/Field.module.css';
import Modal from '../../../components/Modal';
import { ASSIGNABLE_ROLES, type BoardRole, type Member } from '../../../types/board';

interface MemberRoleModalProps {
  member: Member;
  busy: boolean;
  onSubmit: (role: BoardRole) => void;
  onClose: () => void;
}

const ROLE_LABEL: Record<BoardRole, string> = {
  OWNER: 'Propietario',
  WRITER: 'Editor (puede modificar el contenido)',
  READER: 'Lector (solo lectura)',
};

/** OWNER is deliberately not offered: the board refuses to assign it. */
export default function MemberRoleModal({ member, busy, onSubmit, onClose }: MemberRoleModalProps) {
  const [role, setRole] = useState<BoardRole>(member.role === 'READER' ? 'READER' : 'WRITER');

  return (
    <Modal title={`Rol de ${member.name}`} onClose={onClose} testId="member-role-modal">
      <Field label="Nuevo rol" htmlFor="member-role-select">
        <select
          id="member-role-select"
          className={fieldStyles.Control}
          value={role}
          onChange={(e) => setRole(e.target.value as BoardRole)}
          data-testid={`member-role-select-${member.userId}`}
        >
          {ASSIGNABLE_ROLES.map((option) => (
            <option key={option} value={option}>
              {ROLE_LABEL[option]}
            </option>
          ))}
        </select>
      </Field>

      <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 10 }}>
        <Button onClick={onClose} data-testid="member-role-cancel">
          Cancelar
        </Button>
        <Button
          variant="primary"
          onClick={() => onSubmit(role)}
          disabled={busy}
          data-testid="member-role-submit"
        >
          {busy ? 'Guardando…' : 'Guardar'}
        </Button>
      </div>
    </Modal>
  );
}

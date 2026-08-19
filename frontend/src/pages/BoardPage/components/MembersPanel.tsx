import Button from '../../../components/Button';
import type { BoardRole, Member } from '../../../types/board';
import styles from './SidePanel.module.css';

interface MembersPanelProps {
  members: Member[];
  /** Owner-only actions are hidden for everyone else. */
  isOwner: boolean;
  busy: boolean;
  onInvite: () => void;
  onChangeRole: (member: Member) => void;
  onRemove: (member: Member) => void;
}

const ROLE_LABEL: Record<BoardRole, string> = {
  OWNER: 'PROPIETARIO',
  WRITER: 'EDITOR',
  READER: 'LECTOR',
};

function roleClass(role: BoardRole): string {
  if (role === 'OWNER') {
    return styles.owner;
  }
  return role === 'READER' ? styles.reader : '';
}

export default function MembersPanel({
  members,
  isOwner,
  busy,
  onInvite,
  onChangeRole,
  onRemove,
}: MembersPanelProps) {
  return (
    <section className={styles.Section} data-testid="members-panel">
      <div className={styles.SectionHead}>
        <h3 className={styles.SectionTitle}>Miembros ({members.length})</h3>
        <Button
          variant="ghost"
          onClick={onInvite}
          disabled={!isOwner || busy}
          title={isOwner ? undefined : 'Solo el propietario puede invitar'}
          data-testid="invite-member-button"
        >
          Invitar
        </Button>
      </div>

      {members.map((member) => {
        // The owner is a board invariant: their role cannot change and they cannot be removed.
        const manageable = isOwner && member.role !== 'OWNER';
        return (
          <div key={member.userId} className={styles.Row} data-testid={`member-${member.userId}`}>
            <div className={styles.RowBody}>
              <p className={styles.RowName}>{member.name}</p>
              <p className={styles.RowMeta}>{member.email}</p>
            </div>

            <span
              className={`${styles.RoleBadge} ${roleClass(member.role)}`}
              data-testid={`member-role-${member.userId}`}
            >
              {ROLE_LABEL[member.role]}
            </span>

            {manageable && (
              <div className={styles.Actions}>
                <Button
                  variant="ghost"
                  onClick={() => onChangeRole(member)}
                  disabled={busy}
                  data-testid={`member-change-role-${member.userId}`}
                >
                  Rol
                </Button>
                <Button
                  variant="ghost"
                  onClick={() => onRemove(member)}
                  disabled={busy}
                  data-testid={`member-remove-${member.userId}`}
                >
                  Expulsar
                </Button>
              </div>
            )}
          </div>
        );
      })}
    </section>
  );
}

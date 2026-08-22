import { useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { deleteBoard, lockBoard, renameBoard, unlockBoard } from '../../api/boards';
import {
  addCheckItem,
  addChecklistCard,
  addSubTask,
  addTagToCard,
  addTaskCard,
  completeCard,
  moveCard,
  removeCard,
  removeCheckItem,
  removeSubTask,
  removeTagFromCard,
  setCheckItemChecked,
  setSubTaskCompleted,
  updateCard,
  updateSubTask,
} from '../../api/cards';
import { addList, moveList, removeList, renameList } from '../../api/lists';
import { changeMemberRole, inviteByEmail, removeMember } from '../../api/members';
import { addTag, recolorTag, removeTag, renameTag } from '../../api/tags';
import AppHeader from '../../components/AppHeader';
import Button from '../../components/Button';
import ConfirmDialog from '../../components/ConfirmDialog';
import ErrorBanner from '../../components/ErrorBanner';
import Spinner from '../../components/Spinner';
import TextPromptDialog from '../../components/TextPromptDialog';
import { useAuth } from '../../hooks/useAuth';
import type { Board, BoardRole, Member, Tag } from '../../types/board';
import {
  canEditContent,
  canMoveCards,
  canWrite,
  isOwner,
  roleOf,
} from '../../utils/boardPermissions';
import styles from './BoardPage.module.css';
import BoardToolbar from './components/BoardToolbar';
import CardDetailModal from './components/CardDetailModal';
import CardFormModal, { type NewCardDraft } from './components/CardFormModal';
import CardTagsModal from './components/CardTagsModal';
import HistoryModal from './components/HistoryModal';
import HistoryPanel from './components/HistoryPanel';
import ListColumn from './components/ListColumn';
import ListFormModal from './components/ListFormModal';
import MemberRoleModal from './components/MemberRoleModal';
import MembersPanel from './components/MembersPanel';
import MoveCardModal from './components/MoveCardModal';
import SubTaskModal from './components/SubTaskModal';
import TagFilter from './components/TagFilter';
import TagFormModal from './components/TagFormModal';
import TagsPanel from './components/TagsPanel';
import { findCard } from './utils/findCard';
import { useBoard } from './hooks/useBoard';
import { useHistoryPreview } from './hooks/useHistoryPreview';
import { useTagFilter } from './hooks/useTagFilter';

type Dialog =
  | { kind: 'none' }
  | { kind: 'renameBoard' }
  | { kind: 'deleteBoard' }
  | { kind: 'createList' }
  | { kind: 'renameList'; listId: string; currentTitle: string }
  | { kind: 'removeList'; listId: string; title: string }
  | { kind: 'createCard'; listId: string; listTitle: string }
  | { kind: 'moveCard'; cardId: string }
  | { kind: 'renameCard'; cardId: string; currentName: string }
  | { kind: 'editCardDescription'; cardId: string; currentDescription: string }
  | { kind: 'deleteCard'; cardId: string; cardName: string }
  | { kind: 'cardTags'; cardId: string }
  | { kind: 'editSubTask'; cardId: string; subTaskId: string }
  | { kind: 'createTag' }
  | { kind: 'editTag'; tag: Tag }
  | { kind: 'removeTag'; tag: Tag }
  | { kind: 'inviteMember' }
  | { kind: 'memberRole'; member: Member }
  | { kind: 'removeMember'; member: Member }
  | { kind: 'history' };

export default function BoardPage() {
  const { boardId = '' } = useParams<{ boardId: string }>();
  const { session } = useAuth();
  const navigate = useNavigate();

  const { board, loading, busy, error, clearError, reload, apply } = useBoard(boardId);

  const [dialog, setDialog] = useState<Dialog>({ kind: 'none' });
  const [openCardId, setOpenCardId] = useState<string | null>(null);
  const [selectedTagId, setSelectedTagId] = useState<string | null>(null);
  // Bumped after every successful mutation so the history preview and the tag filter refresh.
  const [revision, setRevision] = useState(0);
  const [notice, setNotice] = useState<string | null>(null);

  const { entries: historyEntries, loading: historyLoading } = useHistoryPreview(boardId, revision);
  const { cardsByList } = useTagFilter(boardId, selectedTagId, revision);

  if (loading && !board) {
    return (
      <>
        <AppHeader />
        <Spinner label="Cargando tablero…" />
      </>
    );
  }

  if (!board) {
    return (
      <>
        <AppHeader />
        <main className={styles.BannerHolder} data-testid="board-page-error">
          <ErrorBanner message={error ?? 'No se ha podido cargar el tablero.'} />
          <Button onClick={() => void navigate('/boards')}>Volver a tus tableros</Button>
        </main>
      </>
    );
  }

  const email = session?.email;
  const editable = canEditContent(board, email);
  const movable = canMoveCards(board, email);
  const writable = canWrite(board, email);
  const owner = isOwner(board, email);

  const closeDialog = (): void => setDialog({ kind: 'none' });

  /** Runs a mutation and, on success, closes the dialog and refreshes the derived views. */
  async function run(
    mutation: () => Promise<Board>,
    fallbackMessage?: string,
    options: { closeDialog?: boolean } = { closeDialog: true },
  ): Promise<void> {
    const ok = await apply(mutation, fallbackMessage);
    if (ok) {
      setRevision((current) => current + 1);
      if (options.closeDialog !== false) {
        closeDialog();
      }
    }
  }

  const openCard = openCardId ? findCard(board, openCardId) : null;
  // The card may have been deleted or moved away by the last mutation.
  if (openCardId && !openCard) {
    setOpenCardId(null);
  }

  async function handleDeleteBoard(): Promise<void> {
    try {
      await deleteBoard(boardId);
      void navigate('/boards', { replace: true });
    } catch {
      setNotice('No se ha podido eliminar el tablero.');
      closeDialog();
    }
  }

  async function handleInvite(inviteEmail: string): Promise<void> {
    try {
      await inviteByEmail(boardId, inviteEmail);
      setNotice(`Invitación enviada a ${inviteEmail}.`);
      closeDialog();
    } catch {
      setNotice('No se ha podido enviar la invitación. Revisa el correo indicado.');
    }
  }

  function handleCreateCard(listId: string, draft: NewCardDraft): void {
    if (draft.type === 'TASK') {
      void run(
        () =>
          addTaskCard(boardId, listId, {
            name: draft.name,
            description: draft.description,
            subTasks: draft.items.map((item) => ({ name: item, description: '' })),
            tagIds: draft.tagIds,
          }),
        'No se ha podido crear la tarjeta.',
      );
      return;
    }
    void run(
      () =>
        addChecklistCard(boardId, listId, {
          name: draft.name,
          description: draft.description,
          checkItems: draft.items,
          tagIds: draft.tagIds,
        }),
      'No se ha podido crear la tarjeta.',
    );
  }

  /** Tag assignment has no "set" endpoint, so the diff is applied as a chain of calls. */
  async function handleCardTags(
    cardId: string,
    toAdd: string[],
    toRemove: string[],
  ): Promise<void> {
    for (const tagId of toAdd) {
      const ok = await apply(
        () => addTagToCard(boardId, cardId, tagId),
        'No se ha podido asignar una etiqueta.',
      );
      if (!ok) {
        return;
      }
    }
    for (const tagId of toRemove) {
      const ok = await apply(
        () => removeTagFromCard(boardId, cardId, tagId),
        'No se ha podido retirar una etiqueta.',
      );
      if (!ok) {
        return;
      }
    }
    setRevision((current) => current + 1);
    closeDialog();
  }

  function handleEditTag(tag: Tag, name: string, colorHex: string): void {
    // Only the fields that actually changed are sent; each has its own endpoint.
    if (name !== tag.name && colorHex !== tag.colorHex) {
      void (async () => {
        const ok = await apply(
          () => renameTag(boardId, tag.id, name),
          'No se ha podido renombrar la etiqueta.',
        );
        if (ok) {
          await run(
            () => recolorTag(boardId, tag.id, colorHex),
            'No se ha podido cambiar el color.',
          );
        }
      })();
      return;
    }
    if (name !== tag.name) {
      void run(() => renameTag(boardId, tag.id, name), 'No se ha podido renombrar la etiqueta.');
      return;
    }
    if (colorHex !== tag.colorHex) {
      void run(() => recolorTag(boardId, tag.id, colorHex), 'No se ha podido cambiar el color.');
      return;
    }
    closeDialog();
  }

  const listCount = board.lists.length;

  return (
    <div className={styles.Page} data-testid="board-page">
      <AppHeader />

      <BoardToolbar
        board={board}
        role={roleOf(board, email)}
        canEdit={editable}
        canWrite={writable}
        owner={owner}
        busy={busy}
        onRename={() => setDialog({ kind: 'renameBoard' })}
        onToggleLock={() =>
          void run(
            () => (board.state === 'LOCKED' ? unlockBoard(boardId) : lockBoard(boardId)),
            'No se ha podido cambiar el estado del tablero.',
            { closeDialog: false },
          )
        }
        onDelete={() => setDialog({ kind: 'deleteBoard' })}
        onRefresh={() => void reload()}
      />

      {board.state === 'LOCKED' && (
        <p className={styles.Notice} data-testid="board-locked-notice">
          El tablero está bloqueado: no se pueden crear ni modificar listas y tarjetas. Mover
          tarjetas entre listas sigue permitido.
        </p>
      )}

      {!writable && (
        <p className={styles.Notice} data-testid="board-readonly-notice">
          Tu rol en este tablero es de solo lectura.
        </p>
      )}

      {(error ?? notice) && (
        <div className={styles.BannerHolder}>
          <ErrorBanner
            message={error ?? notice ?? ''}
            onDismiss={() => {
              clearError();
              setNotice(null);
            }}
          />
        </div>
      )}

      <div className={styles.Body}>
        <div className={styles.Lists} data-testid="board-lists">
          {board.lists.map((list, index) => (
            <ListColumn
              key={list.id}
              list={list}
              cards={cardsByList ? (cardsByList.get(list.id) ?? []) : list.cards}
              tags={board.tags}
              index={index}
              listCount={listCount}
              canEdit={editable}
              canMove={movable}
              busy={busy}
              onRename={() =>
                setDialog({ kind: 'renameList', listId: list.id, currentTitle: list.title })
              }
              onRemove={() => setDialog({ kind: 'removeList', listId: list.id, title: list.title })}
              onMove={(targetIndex) =>
                void run(
                  () => moveList(boardId, list.id, targetIndex),
                  'No se ha podido mover la lista.',
                  { closeDialog: false },
                )
              }
              onAddCard={() =>
                setDialog({ kind: 'createCard', listId: list.id, listTitle: list.title })
              }
              onOpenCard={(card) => setOpenCardId(card.id)}
              onMoveCard={(card) => setDialog({ kind: 'moveCard', cardId: card.id })}
            />
          ))}

          <div className={styles.AddList}>
            <Button
              variant="primary"
              onClick={() => setDialog({ kind: 'createList' })}
              disabled={!editable || busy}
              data-testid="add-list-button"
            >
              + Nueva lista
            </Button>
          </div>
        </div>

        <aside className={styles.SidePanel} data-testid="board-side-panel">
          <TagFilter
            tags={board.tags}
            selectedTagId={selectedTagId}
            busy={busy}
            onChange={setSelectedTagId}
          />

          <TagsPanel
            tags={board.tags}
            canEdit={editable}
            busy={busy}
            onCreate={() => setDialog({ kind: 'createTag' })}
            onEdit={(tag) => setDialog({ kind: 'editTag', tag })}
            onRemove={(tag) => setDialog({ kind: 'removeTag', tag })}
          />

          <MembersPanel
            members={board.members}
            isOwner={owner}
            busy={busy}
            onInvite={() => setDialog({ kind: 'inviteMember' })}
            onChangeRole={(member) => setDialog({ kind: 'memberRole', member })}
            onRemove={(member) => setDialog({ kind: 'removeMember', member })}
          />

          <HistoryPanel
            entries={historyEntries}
            loading={historyLoading}
            onOpenAll={() => setDialog({ kind: 'history' })}
          />
        </aside>
      </div>

      {openCard && (
        <CardDetailModal
          card={openCard.card}
          list={openCard.list}
          tags={board.tags}
          canEdit={editable}
          canMove={movable}
          busy={busy}
          onClose={() => setOpenCardId(null)}
          actions={{
            onRename: () =>
              setDialog({
                kind: 'renameCard',
                cardId: openCard.card.id,
                currentName: openCard.card.name,
              }),
            onEditDescription: () =>
              setDialog({
                kind: 'editCardDescription',
                cardId: openCard.card.id,
                currentDescription: openCard.card.description,
              }),
            onDelete: () =>
              setDialog({
                kind: 'deleteCard',
                cardId: openCard.card.id,
                cardName: openCard.card.name,
              }),
            onMove: () => setDialog({ kind: 'moveCard', cardId: openCard.card.id }),
            onToggleComplete: () =>
              void run(
                () => completeCard(boardId, openCard.card.id, openCard.list.id),
                'No se ha podido cambiar el estado de la tarjeta.',
                { closeDialog: false },
              ),
            onManageTags: () => setDialog({ kind: 'cardTags', cardId: openCard.card.id }),
            onAddSubTask: (name, description) =>
              void run(
                () => addSubTask(boardId, openCard.card.id, name, description),
                'No se ha podido añadir la subtarea.',
                { closeDialog: false },
              ),
            onEditSubTask: (subTaskId) =>
              setDialog({ kind: 'editSubTask', cardId: openCard.card.id, subTaskId }),
            onToggleSubTask: (subTaskId, completed) =>
              void run(
                () => setSubTaskCompleted(boardId, openCard.card.id, subTaskId, completed),
                'No se ha podido actualizar la subtarea.',
                { closeDialog: false },
              ),
            onRemoveSubTask: (subTaskId) =>
              void run(
                () => removeSubTask(boardId, openCard.card.id, subTaskId),
                'No se ha podido eliminar la subtarea.',
                { closeDialog: false },
              ),
            onAddCheckItem: (name) =>
              void run(
                () => addCheckItem(boardId, openCard.card.id, name),
                'No se ha podido añadir el elemento.',
                { closeDialog: false },
              ),
            onToggleCheckItem: (checkItemId, checked) =>
              void run(
                () => setCheckItemChecked(boardId, openCard.card.id, checkItemId, checked),
                'No se ha podido actualizar el elemento.',
                { closeDialog: false },
              ),
            onRemoveCheckItem: (checkItemId) =>
              void run(
                () => removeCheckItem(boardId, openCard.card.id, checkItemId),
                'No se ha podido eliminar el elemento.',
                { closeDialog: false },
              ),
          }}
        />
      )}

      {dialog.kind === 'renameBoard' && (
        <TextPromptDialog
          title="Renombrar el tablero"
          label="Nuevo nombre"
          initialValue={board.name}
          busy={busy}
          onSubmit={(name) =>
            void run(() => renameBoard(boardId, name), 'No se ha podido renombrar el tablero.')
          }
          onCancel={closeDialog}
        />
      )}

      {dialog.kind === 'deleteBoard' && (
        <ConfirmDialog
          title="Eliminar el tablero"
          message={`¿Seguro que quieres eliminar «${board.name}»? Esta acción no se puede deshacer.`}
          confirmLabel="Eliminar"
          destructive
          busy={busy}
          onConfirm={() => void handleDeleteBoard()}
          onCancel={closeDialog}
        />
      )}

      {dialog.kind === 'createList' && (
        <ListFormModal
          busy={busy}
          onSubmit={(name, maxSize) =>
            void run(() => addList(boardId, name, maxSize), 'No se ha podido crear la lista.')
          }
          onClose={closeDialog}
        />
      )}

      {dialog.kind === 'renameList' && (
        <TextPromptDialog
          title="Renombrar la lista"
          label="Nuevo nombre"
          initialValue={dialog.currentTitle}
          busy={busy}
          onSubmit={(name) =>
            void run(
              () => renameList(boardId, dialog.listId, name),
              'No se ha podido renombrar la lista.',
            )
          }
          onCancel={closeDialog}
        />
      )}

      {dialog.kind === 'removeList' && (
        <ConfirmDialog
          title="Eliminar la lista"
          message={`¿Eliminar la lista «${dialog.title}» y todas sus tarjetas?`}
          confirmLabel="Eliminar"
          destructive
          busy={busy}
          onConfirm={() =>
            void run(() => removeList(boardId, dialog.listId), 'No se ha podido eliminar la lista.')
          }
          onCancel={closeDialog}
        />
      )}

      {dialog.kind === 'createCard' && (
        <CardFormModal
          listTitle={dialog.listTitle}
          tags={board.tags}
          busy={busy}
          onSubmit={(draft) => handleCreateCard(dialog.listId, draft)}
          onClose={closeDialog}
        />
      )}

      {dialog.kind === 'moveCard' &&
        (() => {
          const located = findCard(board, dialog.cardId);
          if (!located) {
            return null;
          }
          return (
            <MoveCardModal
              card={located.card}
              sourceList={located.list}
              lists={board.lists}
              busy={busy}
              onSubmit={(targetListId) =>
                void run(
                  () => moveCard(boardId, located.card.id, located.list.id, targetListId),
                  'No se ha podido mover la tarjeta.',
                )
              }
              onClose={closeDialog}
            />
          );
        })()}

      {dialog.kind === 'renameCard' && (
        <TextPromptDialog
          title="Renombrar la tarjeta"
          label="Nuevo nombre"
          initialValue={dialog.currentName}
          busy={busy}
          onSubmit={(name) => {
            const located = findCard(board, dialog.cardId);
            if (located) {
              void run(
                () => updateCard(boardId, dialog.cardId, name, located.card.description),
                'No se ha podido renombrar la tarjeta.',
              );
            }
          }}
          onCancel={closeDialog}
        />
      )}

      {dialog.kind === 'editCardDescription' && (
        <TextPromptDialog
          title="Editar la descripción"
          label="Descripción"
          initialValue={dialog.currentDescription}
          busy={busy}
          onSubmit={(description) => {
            const located = findCard(board, dialog.cardId);
            if (located) {
              void run(
                () => updateCard(boardId, dialog.cardId, located.card.name, description),
                'No se ha podido actualizar la descripción.',
              );
            }
          }}
          onCancel={closeDialog}
        />
      )}

      {dialog.kind === 'deleteCard' &&
        (() => {
          const located = findCard(board, dialog.cardId);
          if (!located) {
            return null;
          }
          return (
            <ConfirmDialog
              title="Eliminar la tarjeta"
              message={`¿Eliminar la tarjeta «${dialog.cardName}»?`}
              confirmLabel="Eliminar"
              destructive
              busy={busy}
              onConfirm={() =>
                void run(
                  () => removeCard(boardId, located.list.id, located.card.id),
                  'No se ha podido eliminar la tarjeta.',
                )
              }
              onCancel={closeDialog}
            />
          );
        })()}

      {dialog.kind === 'cardTags' &&
        (() => {
          const located = findCard(board, dialog.cardId);
          if (!located) {
            return null;
          }
          return (
            <CardTagsModal
              card={located.card}
              tags={board.tags}
              busy={busy}
              onSubmit={(toAdd, toRemove) => void handleCardTags(located.card.id, toAdd, toRemove)}
              onClose={closeDialog}
            />
          );
        })()}

      {dialog.kind === 'editSubTask' &&
        (() => {
          const located = findCard(board, dialog.cardId);
          const subTask = located?.card.subTasks.find((item) => item.id === dialog.subTaskId);
          if (!subTask) {
            return null;
          }
          return (
            <SubTaskModal
              subTask={subTask}
              busy={busy}
              onSubmit={(name, description) =>
                void run(
                  () => updateSubTask(boardId, dialog.cardId, subTask.id, name, description),
                  'No se ha podido actualizar la subtarea.',
                )
              }
              onClose={closeDialog}
            />
          );
        })()}

      {dialog.kind === 'createTag' && (
        <TagFormModal
          existingTags={board.tags}
          busy={busy}
          onSubmit={(name, colorHex) =>
            void run(() => addTag(boardId, name, colorHex), 'No se ha podido crear la etiqueta.')
          }
          onClose={closeDialog}
        />
      )}

      {dialog.kind === 'editTag' && (
        <TagFormModal
          tag={dialog.tag}
          existingTags={board.tags}
          busy={busy}
          onSubmit={(name, colorHex) => handleEditTag(dialog.tag, name, colorHex)}
          onClose={closeDialog}
        />
      )}

      {dialog.kind === 'removeTag' && (
        <ConfirmDialog
          title="Eliminar la etiqueta"
          message={`¿Eliminar la etiqueta «${dialog.tag.name}»? Se retirará de todas las tarjetas.`}
          confirmLabel="Eliminar"
          destructive
          busy={busy}
          onConfirm={() =>
            void run(
              () => removeTag(boardId, dialog.tag.id),
              'No se ha podido eliminar la etiqueta.',
            )
          }
          onCancel={closeDialog}
        />
      )}

      {dialog.kind === 'inviteMember' && (
        <TextPromptDialog
          title="Invitar a un miembro"
          label="Correo electrónico"
          placeholder="persona@example.com"
          submitLabel="Invitar"
          busy={busy}
          onSubmit={(inviteEmail) => void handleInvite(inviteEmail)}
          onCancel={closeDialog}
        />
      )}

      {dialog.kind === 'memberRole' && (
        <MemberRoleModal
          member={dialog.member}
          busy={busy}
          onSubmit={(role: BoardRole) =>
            void run(
              () => changeMemberRole(boardId, dialog.member.userId, role),
              'No se ha podido cambiar el rol.',
            )
          }
          onClose={closeDialog}
        />
      )}

      {dialog.kind === 'removeMember' && (
        <ConfirmDialog
          title="Expulsar al miembro"
          message={`¿Expulsar a ${dialog.member.name} del tablero?`}
          confirmLabel="Expulsar"
          destructive
          busy={busy}
          onConfirm={() =>
            void run(
              () => removeMember(boardId, dialog.member.userId),
              'No se ha podido expulsar al miembro.',
            )
          }
          onCancel={closeDialog}
        />
      )}

      {dialog.kind === 'history' && <HistoryModal boardId={boardId} onClose={closeDialog} />}
    </div>
  );
}

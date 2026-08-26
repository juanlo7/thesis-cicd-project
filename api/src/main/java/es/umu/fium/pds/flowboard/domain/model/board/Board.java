package es.umu.fium.pds.flowboard.domain.model.board;

import es.umu.fium.pds.flowboard.domain.events.board.*;
import es.umu.fium.pds.flowboard.domain.exceptions.BoardLockedException;
import es.umu.fium.pds.flowboard.domain.exceptions.CardListNotFoundException;
import es.umu.fium.pds.flowboard.domain.exceptions.CardNotFoundException;
import es.umu.fium.pds.flowboard.domain.exceptions.TagNotFoundException;
import es.umu.fium.pds.flowboard.domain.model.board.card.*;
import es.umu.fium.pds.flowboard.domain.model.board.cardlist.*;
import es.umu.fium.pds.flowboard.domain.model.board.tag.*;
import es.umu.fium.pds.flowboard.domain.model.shared.AggregateRoot;
import es.umu.fium.pds.flowboard.domain.model.user.BoardRole;
import es.umu.fium.pds.flowboard.domain.model.user.Email;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

//Aggregate Root: Board
//Invariantes:
// - Un tablero LOCKED no permite añadir listas ni tarjetas.
// - Un tablero LOCKED sí permite mover tarjetas entre sus listas.
// - Una tarjeta solo puede moverse entre listas de este mismo tablero.
// - La lista de completadas siempre existe y no puede eliminarse.
// - El dueño siempre tiene rol OWNER y no puede ser eliminado ni degradado.
// - Un usuario no puede ser miembro del mismo tablero dos veces.
// - No puede haber dos etiquetas con el mismo nombre en el mismo tablero.
// - No se puede eliminar una etiqueta que no pertenece a este tablero.
public class Board extends AggregateRoot {

    private static final String BOARDID_NULL = "BoardId no puede ser null";
    private static final String OWNERID_NULL = "OwnerId no puede ser null";
    private static final String NOMBRE_NULL = "El nombre no puede ser null";
    private static final String NOMBRE_BLANK = "El nombre no puede estar vacío";
    private static final String EXECUTEDBY_NULL = "ExecutedBy no puede ser null";
    private static final String TARGETUSERID_NULL = "TargetUserId no puede ser null";
    private static final String BOARDROLE_NULL = "BoardRole no puede ser null";
    private static final String CARDLIST_NULL = "CardList no puede ser null";
    private static final String CARDLISTID_NULL = "CardListId no puede ser null";
    private static final String CARDID_NULL = "CardId no puede ser null";
    private static final String SOURCELIST_NULL = "Lista origen no puede ser null";
    private static final String TARGETLIST_NULL = "Lista destino no puede ser null";
    private static final String TAG_NULL = "Tag no puede ser null";
    private static final String TAGID_NULL = "TagId no puede ser null";
    private static final String COLOR_NULL = "El color no puede ser null";
    private static final String ERR_TABLERO_BLOQUEADO = "El tablero ya está bloqueado";
    private static final String ERR_TABLERO_ACTIVO = "El tablero ya está activo";
    private static final String ERR_OWNER_NO_ANADIR = "No se puede añadir un miembro con rol OWNER";
    private static final String ERR_USUARIO_YA_MIEMBRO = "El usuario ya es miembro del tablero";
    private static final String ERR_OWNER_ROL = "No se puede cambiar el rol del dueño";
    private static final String ERR_ASIGNAR_OWNER = "No se puede asignar el rol OWNER";
    private static final String ERR_OWNER_ELIMINAR = "No se puede eliminar al dueño del tablero";
    private static final String ERR_USUARIO_NO_MIEMBRO = "El usuario no es miembro del tablero";
    private static final String ERR_CARD_NO_CARDTASK = "La tarjeta no es de tipo CardTask";
    private static final String ERR_CARD_NO_CHECKLIST = "La tarjeta no es de tipo CardChecklist";
    private static final String DESC_NULL = "La descripción no puede ser null";
    private static final String SUBTASKID_NULL = "SubTaskId no puede ser null";
    private static final String SUBTASK_NULL = "SubTask no puede ser null";
    private static final String CHECKITEM_NULL = "CheckItem no puede ser null";
    private static final String CHECKITEMID_NULL = "CheckItemId no puede ser null";
    private static final String CARD_NULL = "Card no puede ser null";
    private static final String ERR_TAG_YA_EXISTE = "Ya existe un tag con el nombre '";
    private static final String ERR_NO_DELETE_COMPLETEDLIST = "No se puede eliminar la lista de completadas";
    private static final String ERR_NO_COMPLETEDLIST = "No existe lista de completadas en este tablero";
    private static final String OWNEREMAIL_NULL = "OwnerEmail no puede ser null";
    private static final String EMAIL_NULL = "Email no puede ser null";

    private final BoardId id;
    private String name;
    private BoardState state;
    private final UserId ownerId;
    private final List<BoardMember> members;
    private final List<CardList> lists;
    private final List<Tag> tags;


    //Un tablero se crea con estado ACTIVE por defecto, su dueño se añade con rol OWNER
    //y se crean dos listas por defecto (completedList y defaultList)
    public Board(BoardId id, String name, UserId ownerId, Email ownerEmail,
                 String finishedListTitle, String defaultListTitle,
                 Long finishedListMaxSize, Long defaultListMaxSize) {
        Objects.requireNonNull(id, BOARDID_NULL);
        Objects.requireNonNull(name, NOMBRE_NULL);
        Objects.requireNonNull(ownerId, OWNERID_NULL);
        Objects.requireNonNull(ownerEmail, OWNEREMAIL_NULL);
        Objects.requireNonNull(finishedListTitle, "FinishedListTitle no puede ser null");
        Objects.requireNonNull(defaultListTitle, "DefaultListTitle no puede ser null");
        if (name.isBlank()) throw new IllegalArgumentException(NOMBRE_BLANK);

        this.id = id;
        this.name = name;
        this.state = BoardState.ACTIVE;
        this.ownerId = ownerId;
        this.members = new ArrayList<>();
        this.lists = new ArrayList<>();
        this.tags = new ArrayList<>();

        this.members.add(BoardMember.owner(ownerId));
        CardList completedList = CardList.generateUndroppeableCardList(
                CardListId.generate(), finishedListTitle, finishedListMaxSize);
        CardList defaultList = new CardList(
                CardListId.generate(), defaultListTitle, defaultListMaxSize);
        this.lists.add(completedList);
        this.lists.add(defaultList);
        registerEvent(new BoardCreatedEvent(id, name, ownerId, ownerEmail));
    }

    //Constructor de reconstitución
    private Board(BoardId id, String name, BoardState state, UserId ownerId,
                  List<BoardMember> members, List<CardList> lists, List<Tag> tags) {
        this.id = id;
        this.name = name;
        this.state = state;
        this.ownerId = ownerId;
        this.members = new ArrayList<>(members);
        this.lists = new ArrayList<>(lists);
        this.tags = new ArrayList<>(tags);
    }

    public static Board reconstitute(BoardId id, String name, BoardState state, UserId ownerId,
                                     List<BoardMember> members, List<CardList> lists, List<Tag> tags) {
        return new Board(id, name, state, ownerId, members, lists, tags);
    }

    //Métodos para gestionar el tablero

    public void rename(String newName, UserId executedBy) {
        Objects.requireNonNull(newName, NOMBRE_NULL);
        Objects.requireNonNull(executedBy, EXECUTEDBY_NULL);
        if (newName.isBlank()) throw new IllegalArgumentException(NOMBRE_BLANK);

        String oldName = this.name;
        this.name = newName;
        registerEvent(new BoardRenamedEvent(id, oldName, newName, executedBy));
    }

    public void lock(UserId executedBy) {
        Objects.requireNonNull(executedBy, EXECUTEDBY_NULL);
        if (this.state == BoardState.LOCKED) {
            throw new IllegalStateException(ERR_TABLERO_BLOQUEADO);
        }

        this.state = BoardState.LOCKED;
        registerEvent(new BoardLockedEvent(id, name, executedBy));
    }

    public void unlock(UserId executedBy) {
        Objects.requireNonNull(executedBy, EXECUTEDBY_NULL);
        if (this.state == BoardState.ACTIVE) {
            throw new IllegalStateException(ERR_TABLERO_ACTIVO);
        }

        this.state = BoardState.ACTIVE;
        registerEvent(new BoardUnlockedEvent(id, name, executedBy));
    }

    //Métodos para gestionar los miembros

    public void addMember(UserId targetUserId, BoardRole role, Email email, UserId executedBy) {
        Objects.requireNonNull(targetUserId, TARGETUSERID_NULL);
        Objects.requireNonNull(role, BOARDROLE_NULL);
        Objects.requireNonNull(email, EMAIL_NULL);
        Objects.requireNonNull(executedBy, EXECUTEDBY_NULL);

        if (role == BoardRole.OWNER)
            throw new IllegalArgumentException(ERR_OWNER_NO_ANADIR);
        if (isMember(targetUserId))
            throw new IllegalStateException(ERR_USUARIO_YA_MIEMBRO);

        members.add(new BoardMember(targetUserId, role));
        registerEvent(new BoardMemberAddedEvent(id, targetUserId, role, executedBy, email));
    }

    public void changeMemberRole(UserId targetUserId, BoardRole newRole, Email email, UserId executedBy) {
        Objects.requireNonNull(targetUserId, TARGETUSERID_NULL);
        Objects.requireNonNull(newRole, BOARDROLE_NULL);
        Objects.requireNonNull(email, EMAIL_NULL);
        Objects.requireNonNull(executedBy, EXECUTEDBY_NULL);

        if (targetUserId.equals(ownerId))
            throw new IllegalStateException(ERR_OWNER_ROL);
        if (newRole == BoardRole.OWNER)
            throw new IllegalArgumentException(ERR_ASIGNAR_OWNER);

        BoardMember member = findMember(targetUserId);
        members.remove(member);
        members.add(member.withRole(newRole));
        registerEvent(new BoardMemberRoleChangedEvent(id, targetUserId, newRole, executedBy, email));
    }


    public void removeMember(UserId targetUserId, Email email, UserId executedBy) {
        Objects.requireNonNull(targetUserId, TARGETUSERID_NULL);
        Objects.requireNonNull(email, EMAIL_NULL);
        Objects.requireNonNull(executedBy, EXECUTEDBY_NULL);

        if (targetUserId.equals(ownerId))
            throw new IllegalStateException(ERR_OWNER_ELIMINAR);

        BoardMember member = findMember(targetUserId);
        members.remove(member);
        registerEvent(new BoardMemberRemovedEvent(id, targetUserId, executedBy, email));
    }

    //Métodos para gestionar listas

    public void addList(CardList cardList, UserId executedBy) {
        Objects.requireNonNull(cardList, CARDLIST_NULL);
        Objects.requireNonNull(executedBy, EXECUTEDBY_NULL);
        assertNotLocked();

        lists.add(cardList);
        registerEvent(new ListAddedEvent(id, cardList.getId(), cardList.getTitle(), executedBy));
    }

    public void removeList(CardListId listId, UserId executedBy) {
        Objects.requireNonNull(listId, CARDLISTID_NULL);
        Objects.requireNonNull(executedBy, EXECUTEDBY_NULL);
        assertNotLocked();

        CardList list = findList(listId);

        if (list.isUndroppable()) {
            throw new IllegalStateException(ERR_NO_DELETE_COMPLETEDLIST);
        }

        lists.remove(list);
        registerEvent(new ListRemovedEvent(id, listId, list.getTitle(), executedBy));
    }

    public void renameList(CardListId listId, String newName, UserId executedBy) {
        Objects.requireNonNull(listId, CARDLISTID_NULL);
        Objects.requireNonNull(newName, NOMBRE_NULL);
        Objects.requireNonNull(executedBy, EXECUTEDBY_NULL);
        if (newName.isBlank()) throw new IllegalArgumentException(NOMBRE_BLANK);

        CardList list = findList(listId);
        String oldName = list.getTitle();
        list.setTitle(newName);
        registerEvent(new ListRenamedEvent(id, listId, oldName, newName, executedBy));
    }

    public void moveList(CardListId listId, int targetIndex, UserId executedBy) {
        Objects.requireNonNull(listId, CARDLISTID_NULL);
        Objects.requireNonNull(executedBy, EXECUTEDBY_NULL);
        CardList list = findList(listId);
        int oldIndex = lists.indexOf(list);
        if (oldIndex < 0) {
            throw new CardListNotFoundException(listId);
        }
        if (targetIndex < 0 || targetIndex >= lists.size()) {
            throw new IllegalArgumentException("Índice de destino fuera de rango");
        }
        if (oldIndex == targetIndex) return;
        lists.remove(oldIndex);
        lists.add(targetIndex, list);
        registerEvent(new ListMovedEvent(id, listId, list.getTitle(), oldIndex, targetIndex, executedBy));
    }

    //Métodos para gestionar tarjetas

    public void addCard(Card card, CardListId listId, UserId executedBy) {
        Objects.requireNonNull(card, CARD_NULL);
        Objects.requireNonNull(listId, CARDLISTID_NULL);
        Objects.requireNonNull(executedBy, EXECUTEDBY_NULL);
        assertNotLocked();

        CardList cardList = this.findList(listId);
        cardList.assertHasCapacity();
        cardList.insert(card);

        if (card instanceof CardTask) {
            registerEvent(new CardTaskAddedEvent(id, card.getId(), card.getName(), listId, cardList.getTitle(), executedBy));
        } else if (card instanceof CardChecklist) {
            registerEvent(new CardChecklistAddedEvent(id, card.getId(), card.getName(), listId, cardList.getTitle(), executedBy));
        }
    }

    public void removeCard(CardId cardId, CardListId listId, UserId executedBy) {
        Objects.requireNonNull(cardId, CARDID_NULL);
        Objects.requireNonNull(listId, CARDLISTID_NULL);
        Objects.requireNonNull(executedBy, EXECUTEDBY_NULL);

        CardList cardList = this.findList(listId);
        Card card = cardList.remove(cardId);
        registerEvent(new CardRemovedEvent(id, cardId, card.getName(), listId, cardList.getTitle(), executedBy));
    }

    public void moveCard(CardId cardId, CardListId sourceListId, CardListId targetListId, UserId executedBy) {
        Objects.requireNonNull(cardId, CARDID_NULL);
        Objects.requireNonNull(sourceListId, SOURCELIST_NULL);
        Objects.requireNonNull(targetListId, TARGETLIST_NULL);
        Objects.requireNonNull(executedBy, EXECUTEDBY_NULL);

        CardList source = findList(sourceListId);
        CardList target = findList(targetListId);

        if (sourceListId.equals(targetListId)) return;

        target.assertHasCapacity();

        Card card = source.remove(cardId);

        if (target.isUndroppable() && !card.isCompleted()) {
            card.complete(executedBy);
            registerEvent(new CardCompletedEvent(id, cardId, card.getName(), executedBy));
        }

        if (source.isUndroppable() && card.isCompleted()) {
            card.uncomplete(executedBy);
            registerEvent(new CardUncompletedEvent(id, cardId, card.getName(), executedBy));
        }

        target.insert(card);
        registerEvent(new CardMovedEvent(id, cardId, card.getName(),
                sourceListId, source.getTitle(),
                targetListId, target.getTitle(),
                executedBy));
    }

    public void renameCard(CardId cardId, String newName, UserId executedBy) {
        Objects.requireNonNull(cardId, CARDID_NULL);
        Objects.requireNonNull(newName, NOMBRE_NULL);
        Objects.requireNonNull(executedBy, EXECUTEDBY_NULL);

        Card card = findCard(cardId);
        String oldName = card.getName();
        card.rename(newName, executedBy);
        registerEvent(new CardRenamedEvent(id, cardId, oldName, newName, executedBy));
    }

    public void changeCardDescription(CardId cardId, String newDescription, UserId executedBy) {
        Objects.requireNonNull(cardId, CARDID_NULL);
        Objects.requireNonNull(newDescription, DESC_NULL);
        Objects.requireNonNull(executedBy, EXECUTEDBY_NULL);

        Card card = findCard(cardId);
        card.changeDescription(newDescription, executedBy);
        registerEvent(new CardDescriptionChangedEvent(id, cardId, card.getName(), executedBy));
    }

    public void completeCard(CardId cardId, CardListId sourceListId, UserId executedBy) {
        Objects.requireNonNull(cardId, CARDID_NULL);
        Objects.requireNonNull(sourceListId, CARDLISTID_NULL);
        Objects.requireNonNull(executedBy, EXECUTEDBY_NULL);

        moveCard(cardId, sourceListId, findCompletedList().getId(), executedBy);
    }

    public void addTagToCard(CardId cardId, TagId tagId, UserId executedBy) {
        Objects.requireNonNull(cardId, CARDID_NULL);
        Objects.requireNonNull(tagId, TAGID_NULL);
        Objects.requireNonNull(executedBy, EXECUTEDBY_NULL);

        Card card = findCard(cardId);
        Tag tag = findTag(tagId);
        card.addTag(tagId, executedBy);
        registerEvent(new CardTagAddedEvent(id, cardId, card.getName(), tagId, tag.name(), executedBy));
    }

    public void removeTagFromCard(CardId cardId, TagId tagId, UserId executedBy) {
        Objects.requireNonNull(cardId, CARDID_NULL);
        Objects.requireNonNull(tagId, TAGID_NULL);
        Objects.requireNonNull(executedBy, EXECUTEDBY_NULL);

        Card card = findCard(cardId);
        Tag tag = findTag(tagId);
        card.removeTag(tagId, executedBy);
        registerEvent(new CardTagRemovedEvent(id, cardId, card.getName(), tagId, tag.name(), executedBy));
    }

    public void addSubTask(CardId cardId, SubTask subTask, UserId executedBy) {
        Objects.requireNonNull(cardId, CARDID_NULL);
        Objects.requireNonNull(subTask, SUBTASK_NULL);
        Objects.requireNonNull(executedBy, EXECUTEDBY_NULL);

        CardTask cardTask = asCardTask(cardId);
        cardTask.addSubTask(subTask, executedBy);
        registerEvent(new SubTaskAddedEvent(id, cardId, cardTask.getName(),
                subTask.getId(), subTask.getName(), executedBy));
    }

    public void removeSubTask(CardId cardId, SubTaskId subTaskId, UserId executedBy) {
        Objects.requireNonNull(cardId, CARDID_NULL);
        Objects.requireNonNull(subTaskId, SUBTASKID_NULL);
        Objects.requireNonNull(executedBy, EXECUTEDBY_NULL);

        CardTask cardTask = asCardTask(cardId);
        String subTaskName = findSubTaskName(cardTask, subTaskId);
        cardTask.removeSubTask(subTaskId, executedBy);
        registerEvent(new SubTaskRemovedEvent(id, cardId, cardTask.getName(), subTaskId, subTaskName, executedBy));
    }

    public void updateSubTask(CardId cardId, SubTaskId subTaskId, String newName, String newDescription, UserId executedBy) {
        Objects.requireNonNull(cardId, CARDID_NULL);
        Objects.requireNonNull(subTaskId, SUBTASKID_NULL);
        Objects.requireNonNull(executedBy, EXECUTEDBY_NULL);

        CardTask cardTask = asCardTask(cardId);
        String oldName = findSubTaskName(cardTask, subTaskId);
        cardTask.updateSubTask(subTaskId, newName, newDescription, executedBy);
        registerEvent(new SubTaskUpdatedEvent(id, cardId, cardTask.getName(), subTaskId, oldName, newName, executedBy));
    }

    public void completeSubTask(CardId cardId, SubTaskId subTaskId, UserId executedBy) {
        Objects.requireNonNull(cardId, CARDID_NULL);
        Objects.requireNonNull(subTaskId, SUBTASKID_NULL);
        Objects.requireNonNull(executedBy, EXECUTEDBY_NULL);

        CardTask cardTask = asCardTask(cardId);
        String subTaskName = findSubTaskName(cardTask, subTaskId);
        cardTask.completeSubTask(subTaskId, executedBy);
        registerEvent(new SubTaskCompletedEvent(id, cardId, cardTask.getName(), subTaskId, subTaskName, executedBy));
    }

    public void uncompleteSubTask(CardId cardId, SubTaskId subTaskId, UserId executedBy) {
        Objects.requireNonNull(cardId, CARDID_NULL);
        Objects.requireNonNull(subTaskId, SUBTASKID_NULL);
        Objects.requireNonNull(executedBy, EXECUTEDBY_NULL);

        CardTask cardTask = asCardTask(cardId);
        String subTaskName = findSubTaskName(cardTask, subTaskId);
        cardTask.uncompleteSubTask(subTaskId, executedBy);
        registerEvent(new SubTaskUncompletedEvent(id, cardId, cardTask.getName(), subTaskId, subTaskName, executedBy));
    }

    public void addCheckItem(CardId cardId, CheckItem checkItem, UserId executedBy) {
        Objects.requireNonNull(cardId, CARDID_NULL);
        Objects.requireNonNull(checkItem, CHECKITEM_NULL);
        Objects.requireNonNull(executedBy, EXECUTEDBY_NULL);

        CardChecklist cardChecklist = asCardChecklist(cardId);
        cardChecklist.addCheckItem(checkItem, executedBy);
        registerEvent(new CheckItemAddedEvent(id, cardId, cardChecklist.getName(), checkItem.getId(), checkItem.getName(), executedBy));
    }

    public void removeCheckItem(CardId cardId, CheckItemId checkItemId, UserId executedBy) {
        Objects.requireNonNull(cardId, CARDID_NULL);
        Objects.requireNonNull(checkItemId, CHECKITEMID_NULL);
        Objects.requireNonNull(executedBy, EXECUTEDBY_NULL);

        CardChecklist cardChecklist = asCardChecklist(cardId);
        String checkItemName = findCheckItemName(cardChecklist, checkItemId);
        cardChecklist.removeCheckItem(checkItemId, executedBy);
        registerEvent(new CheckItemRemovedEvent(id, cardId, cardChecklist.getName(), checkItemId, checkItemName, executedBy));
    }

    public void checkItem(CardId cardId, CheckItemId checkItemId, UserId executedBy) {
        Objects.requireNonNull(cardId, CARDID_NULL);
        Objects.requireNonNull(checkItemId, CHECKITEMID_NULL);
        Objects.requireNonNull(executedBy, EXECUTEDBY_NULL);

        CardChecklist cardChecklist = asCardChecklist(cardId);
        String checkItemName = findCheckItemName(cardChecklist, checkItemId);
        cardChecklist.checkItem(checkItemId, executedBy);
        registerEvent(new CheckItemCheckedEvent(id, cardId, cardChecklist.getName(), checkItemId, checkItemName, executedBy));
    }

    public void uncheckItem(CardId cardId, CheckItemId checkItemId, UserId executedBy) {
        Objects.requireNonNull(cardId, CARDID_NULL);
        Objects.requireNonNull(checkItemId, CHECKITEMID_NULL);
        Objects.requireNonNull(executedBy, EXECUTEDBY_NULL);

        CardChecklist cardChecklist = asCardChecklist(cardId);
        String checkItemName = findCheckItemName(cardChecklist, checkItemId);
        cardChecklist.uncheckItem(checkItemId, executedBy);
        registerEvent(new CheckItemUncheckedEvent(id, cardId, cardChecklist.getName(), checkItemId, checkItemName, executedBy));
    }

    //Métodos para gestionar etiquetas

    public void addTag(Tag tag, UserId executedBy) {
        Objects.requireNonNull(tag, TAG_NULL);
        Objects.requireNonNull(executedBy, EXECUTEDBY_NULL);

        if (tags.stream().anyMatch(t -> t.name().equalsIgnoreCase(tag.name()))) {
            throw new IllegalStateException(ERR_TAG_YA_EXISTE + tag.name() + "'");
        }

        tags.add(tag);
        registerEvent(new TagAddedEvent(id, tag.id(), tag.name(), tag.colorHex().value(), executedBy));
    }

    public void removeTag(TagId tagId, UserId executedBy) {
        Objects.requireNonNull(tagId, TAGID_NULL);
        Objects.requireNonNull(executedBy, EXECUTEDBY_NULL);

        Tag tag = findTag(tagId);
        tags.remove(tag);

        lists.stream()
                .flatMap(l -> l.getCards().stream())
                .filter(c -> c.getTags().contains(tagId))
                .forEach(c -> {
                    c.removeTag(tagId, executedBy);
                    registerEvent(new CardTagRemovedEvent(id, c.getId(), c.getName(), tagId, tag.name(), executedBy));
                });

        registerEvent(new TagRemovedEvent(id, tagId, tag.name(), executedBy));
    }

    public void renameTag(TagId tagId, String newName, UserId executedBy) {
        Objects.requireNonNull(tagId, TAGID_NULL);
        Objects.requireNonNull(newName, NOMBRE_NULL);
        Objects.requireNonNull(executedBy, EXECUTEDBY_NULL);
        if (newName.isBlank()) throw new IllegalArgumentException(NOMBRE_BLANK);

        if (tags.stream().anyMatch(t -> t.name().equalsIgnoreCase(newName) && !t.id().equals(tagId))) {
            throw new IllegalStateException(ERR_TAG_YA_EXISTE + newName + "'");
        }

        Tag oldTag = findTag(tagId);
        tags.remove(oldTag);
        tags.add(new Tag(tagId, newName, oldTag.colorHex()));
        registerEvent(new TagRenamedEvent(id, tagId, oldTag.name(), newName, executedBy));
    }

    public void recolorTag(TagId tagId, String newColor, UserId executedBy) {
        Objects.requireNonNull(tagId, TAGID_NULL);
        Objects.requireNonNull(newColor, COLOR_NULL);
        Objects.requireNonNull(executedBy, EXECUTEDBY_NULL);

        Tag oldTag = findTag(tagId);
        tags.remove(oldTag);
        tags.add(new Tag(tagId, oldTag.name(), HexColor.of(newColor)));
        registerEvent(new TagRecoloredEvent(id, tagId, oldTag.name(), newColor, executedBy));
    }

    //Permisos de usuarios

    public boolean canRead(UserId userId) {
        return isMember(userId);
    }

    public boolean canWrite(UserId userId) {
        return members.stream()
                .filter(m -> m.userId().equals(userId))
                .anyMatch(BoardMember::canWrite);
    }

    public boolean isOwner(UserId userId) {
        return ownerId.equals(userId);
    }

    public boolean isMember(UserId userId) {
        return members.stream().anyMatch(m -> m.userId().equals(userId));
    }

    //Getters

    public BoardId getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public BoardState getState() {
        return state;
    }

    public UserId getOwnerId() {
        return ownerId;
    }

    public boolean isLocked() {
        return this.state == BoardState.LOCKED;
    }

    public boolean isActive() {
        return this.state == BoardState.ACTIVE;
    }

    public List<BoardMember> getMembers() {
        return Collections.unmodifiableList(members);
    }

    public List<CardList> getLists() {
        return Collections.unmodifiableList(lists);
    }

    public List<Tag> getTags() {
        return Collections.unmodifiableList(tags);
    }

    //Equals, hashcode, tostring

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Board other)) return false;
        return Objects.equals(id, other.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "Board{id=" + id + ", name='" + name + "', state=" + state + ", members=" + members.size() + "}";
    }

    //Métodos privados

    private void assertNotLocked() {
        if (this.state == BoardState.LOCKED)
            throw new BoardLockedException(this.id);
    }

    private CardList findList(CardListId listId) {
        return lists.stream()
                .filter(l -> l.getId().equals(listId))
                .findFirst()
                .orElseThrow(() -> new CardListNotFoundException(listId));
    }

    private Card findCard(CardId cardId) {
        return lists.stream()
                .flatMap(l -> l.getCards().stream())
                .filter(c -> c.getId().equals(cardId))
                .findFirst()
                .orElseThrow(() -> new CardNotFoundException(cardId));
    }

    private CardTask asCardTask(CardId cardId) {
        Card card = findCard(cardId);
        if (!(card instanceof CardTask)) {
            throw new IllegalStateException(ERR_CARD_NO_CARDTASK);
        }
        return (CardTask) card;
    }

    private CardChecklist asCardChecklist(CardId cardId) {
        Card card = findCard(cardId);
        if (!(card instanceof CardChecklist)) {
            throw new IllegalStateException(ERR_CARD_NO_CHECKLIST);
        }
        return (CardChecklist) card;
    }

    private BoardMember findMember(UserId userId) {
        return members.stream()
                .filter(m -> m.userId().equals(userId))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(ERR_USUARIO_NO_MIEMBRO));
    }

    private Tag findTag(TagId tagId) {
        return tags.stream()
                .filter(t -> t.id().equals(tagId))
                .findFirst()
                .orElseThrow(() -> new TagNotFoundException(tagId));
    }

    private CardList findCompletedList() {
        return lists.stream()
                .filter(CardList::isUndroppable)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(ERR_NO_COMPLETEDLIST));
    }

    private String findSubTaskName(CardTask cardTask, SubTaskId subTaskId) {
        return cardTask.getSubTasks().stream()
                .filter(s -> s.getId().equals(subTaskId))
                .map(SubTask::getName)
                .findFirst()
                .orElse(subTaskId.value());
    }

    private String findCheckItemName(CardChecklist cardChecklist, CheckItemId checkItemId) {
        return cardChecklist.getCheckItems().stream()
                .filter(c -> c.getId().equals(checkItemId))
                .map(CheckItem::getName)
                .findFirst()
                .orElse(checkItemId.value());
    }

}

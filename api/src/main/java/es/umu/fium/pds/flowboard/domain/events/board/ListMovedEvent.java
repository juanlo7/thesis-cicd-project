package es.umu.fium.pds.flowboard.domain.events.board;

import es.umu.fium.pds.flowboard.domain.events.DomainEvent;
import es.umu.fium.pds.flowboard.domain.model.board.BoardId;
import es.umu.fium.pds.flowboard.domain.model.board.cardlist.CardListId;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;

public class ListMovedEvent extends DomainEvent {
    private final BoardId boardId;
    private final CardListId listId;
    private final String listName;
    private final int oldIndex;
    private final int newIndex;

    public ListMovedEvent(BoardId boardId, CardListId listId, String listName, int oldIndex, int newIndex, UserId executedBy) {
        super(executedBy);
        this.boardId = boardId;
        this.listId = listId;
        this.listName = listName;
        this.oldIndex = oldIndex;
        this.newIndex = newIndex;
    }

    @Override
    public String getEventType() {
        return "LIST_MOVED";
    }

    @Override
    public BoardId getBoardId() {
        return boardId;
    }

    @Override
    public String buildDescription() {
        return "Lista '" + listName + "' movida de posición " + oldIndex + " a " + newIndex;
    }

    public CardListId getListId() {
        return listId;
    }

    public String getListName() {
        return listName;
    }

    public int getOldIndex() {
        return oldIndex;
    }

    public int getNewIndex() {
        return newIndex;
    }
}
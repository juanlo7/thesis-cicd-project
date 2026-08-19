package es.umu.fium.pds.flowboard.domain.events.board;

import es.umu.fium.pds.flowboard.domain.events.DomainEvent;
import es.umu.fium.pds.flowboard.domain.model.board.BoardId;
import es.umu.fium.pds.flowboard.domain.model.board.cardlist.CardListId;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;

public class ListAddedEvent extends DomainEvent {

    private final BoardId    boardId;
    private final CardListId listId;
    private final String     listName;

    public ListAddedEvent(BoardId boardId, CardListId listId, String listName, UserId executedBy) {
        super(executedBy);
        this.boardId  = boardId;
        this.listId   = listId;
        this.listName = listName;
    }

    @Override public String  getEventType()    { return "LIST_ADDED"; }
    @Override public BoardId getBoardId()       { return boardId; }
    @Override public String  buildDescription() {
        return "Lista '" + listName + "' añadida";
    }

    public CardListId getListId()   { return listId; }
    public String     getListName() { return listName; }
}
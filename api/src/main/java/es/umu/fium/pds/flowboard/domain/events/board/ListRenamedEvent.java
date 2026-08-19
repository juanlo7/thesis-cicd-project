package es.umu.fium.pds.flowboard.domain.events.board;

import es.umu.fium.pds.flowboard.domain.events.DomainEvent;
import es.umu.fium.pds.flowboard.domain.model.board.BoardId;
import es.umu.fium.pds.flowboard.domain.model.board.cardlist.CardListId;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;

public class ListRenamedEvent extends DomainEvent {

    private final BoardId    boardId;
    private final CardListId listId;
    private final String     oldName;
    private final String     newName;

    public ListRenamedEvent(BoardId boardId, CardListId listId, String oldName, String newName, UserId executedBy) {
        super(executedBy);
        this.boardId = boardId;
        this.listId  = listId;
        this.oldName = oldName;
        this.newName = newName;
    }

    @Override public String  getEventType()    { return "LIST_RENAMED"; }
    @Override public BoardId getBoardId()       { return boardId; }
    @Override public String  buildDescription() {
        return "Lista renombrada de '" + oldName + "' a '" + newName + "'";
    }

    public CardListId getListId()  { return listId; }
    public String     getOldName() { return oldName; }
    public String     getNewName() { return newName; }
}
package es.umu.fium.pds.flowboard.domain.events.board;

import es.umu.fium.pds.flowboard.domain.events.DomainEvent;
import es.umu.fium.pds.flowboard.domain.model.board.BoardId;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;

public class BoardRenamedEvent extends DomainEvent {

    private final BoardId boardId;
    private final String  oldName;
    private final String  newName;

    public BoardRenamedEvent(BoardId boardId, String oldName, String newName, UserId executedBy) {
        super(executedBy);
        this.boardId = boardId;
        this.oldName = oldName;
        this.newName = newName;
    }

    @Override public String  getEventType()    { return "BOARD_RENAMED"; }
    @Override public BoardId getBoardId()       { return boardId; }
    @Override public String  buildDescription() {
        return "Tablero renombrado de '" + oldName + "' a '" + newName + "'";
    }

    public String getOldName() { return oldName; }
    public String getNewName() { return newName; }
}
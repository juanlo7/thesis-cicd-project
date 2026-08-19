package es.umu.fium.pds.flowboard.domain.events.board;

import es.umu.fium.pds.flowboard.domain.events.DomainEvent;
import es.umu.fium.pds.flowboard.domain.model.board.BoardId;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;

public class BoardUnlockedEvent extends DomainEvent {

    private final BoardId boardId;
    private final String  boardName;

    public BoardUnlockedEvent(BoardId boardId, String boardName, UserId executedBy) {
        super(executedBy);
        this.boardId   = boardId;
        this.boardName = boardName;
    }

    @Override public String  getEventType()    { return "BOARD_UNLOCKED"; }
    @Override public BoardId getBoardId()       { return boardId; }
    @Override public String  buildDescription() {
        return "Tablero '" + boardName + "' desbloqueado";
    }

    public String getBoardName() { return boardName; }
}
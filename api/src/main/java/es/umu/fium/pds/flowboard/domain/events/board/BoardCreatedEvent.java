package es.umu.fium.pds.flowboard.domain.events.board;

import es.umu.fium.pds.flowboard.domain.events.DomainEvent;
import es.umu.fium.pds.flowboard.domain.model.board.BoardId;
import es.umu.fium.pds.flowboard.domain.model.user.Email;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;

public class BoardCreatedEvent extends DomainEvent {

    private final BoardId boardId;
    private final String  boardName;
    private final Email   ownerEmail;

    public BoardCreatedEvent(BoardId boardId, String boardName, UserId executedBy, Email ownerEmail) {
        super(executedBy);
        this.boardId    = boardId;
        this.boardName  = boardName;
        this.ownerEmail = ownerEmail;
    }

    @Override public String  getEventType()    { return "BOARD_CREATED"; }
    @Override public BoardId getBoardId()       { return boardId; }
    @Override public String  buildDescription() {
        return "Tablero '" + boardName + "' creado por '" + ownerEmail.getValue() + "'";
    }

    public String getBoardName()  { return boardName; }
    public Email  getOwnerEmail() { return ownerEmail; }
}
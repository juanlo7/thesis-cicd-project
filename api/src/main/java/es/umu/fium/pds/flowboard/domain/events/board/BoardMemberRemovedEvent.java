package es.umu.fium.pds.flowboard.domain.events.board;

import es.umu.fium.pds.flowboard.domain.events.DomainEvent;
import es.umu.fium.pds.flowboard.domain.model.board.BoardId;
import es.umu.fium.pds.flowboard.domain.model.user.Email;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;

public class BoardMemberRemovedEvent extends DomainEvent {

    private final BoardId boardId;
    private final UserId  targetUserId;
    private final Email email;


    public BoardMemberRemovedEvent(BoardId boardId, UserId targetUserId, UserId executedBy, Email email) {
        super(executedBy);
        this.boardId      = boardId;
        this.targetUserId = targetUserId;
        this.email = email;

    }

    @Override public String  getEventType()    { return "BOARD_MEMBER_REMOVED"; }
    @Override public BoardId getBoardId()       { return boardId; }
    @Override public String  buildDescription() {
        return "Usuario '" + email + "' eliminado del tablero";
    }

    public UserId getTargetUserId() { return targetUserId; }
}
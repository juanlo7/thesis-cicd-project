package es.umu.fium.pds.flowboard.domain.events.board;

import es.umu.fium.pds.flowboard.domain.events.DomainEvent;
import es.umu.fium.pds.flowboard.domain.model.board.BoardId;
import es.umu.fium.pds.flowboard.domain.model.user.BoardRole;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;
import es.umu.fium.pds.flowboard.domain.model.user.Email;


public class BoardMemberAddedEvent extends DomainEvent {

    private final BoardId   boardId;
    private final UserId    targetUserId;
    private final BoardRole role;
    private final Email email;

    public BoardMemberAddedEvent(BoardId boardId, UserId targetUserId, BoardRole role, UserId executedBy, Email email) {
        super(executedBy);
        this.boardId      = boardId;
        this.targetUserId = targetUserId;
        this.role         = role;
        this.email = email;
    }

    @Override public String  getEventType()    { return "BOARD_MEMBER_ADDED"; }
    @Override public BoardId getBoardId()       { return boardId; }
    @Override public String  buildDescription() {
        return "Usuario " + email.getValue() + " añadido con rol " + role.name();
    }

    public UserId    getTargetUserId() { return targetUserId; }
    public BoardRole getRole()         { return role; }
}
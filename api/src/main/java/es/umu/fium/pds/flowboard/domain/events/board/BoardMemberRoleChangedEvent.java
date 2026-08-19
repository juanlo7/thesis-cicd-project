package es.umu.fium.pds.flowboard.domain.events.board;

import es.umu.fium.pds.flowboard.domain.events.DomainEvent;
import es.umu.fium.pds.flowboard.domain.model.board.BoardId;
import es.umu.fium.pds.flowboard.domain.model.user.BoardRole;
import es.umu.fium.pds.flowboard.domain.model.user.Email;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;

public class BoardMemberRoleChangedEvent extends DomainEvent {

    private final BoardId   boardId;
    private final UserId    targetUserId;
    private final BoardRole newRole;
    private final Email email;


    public BoardMemberRoleChangedEvent(BoardId boardId, UserId targetUserId, BoardRole newRole, UserId executedBy, Email email) {
        super(executedBy);
        this.boardId      = boardId;
        this.targetUserId = targetUserId;
        this.newRole      = newRole;
        this.email = email;
    }

    @Override public String  getEventType()    { return "BOARD_MEMBER_ROLE_CHANGED"; }
    @Override public BoardId getBoardId()       { return boardId; }
    @Override public String  buildDescription() {
        return "Rol de '" + email + "' cambiado a " + newRole.name();
    }

    public UserId    getTargetUserId() { return targetUserId; }
    public BoardRole getNewRole()      { return newRole; }
}
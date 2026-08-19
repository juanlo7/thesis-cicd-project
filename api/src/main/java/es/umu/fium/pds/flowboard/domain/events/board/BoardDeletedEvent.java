package es.umu.fium.pds.flowboard.domain.events.board;

import es.umu.fium.pds.flowboard.domain.events.DomainEvent;
import es.umu.fium.pds.flowboard.domain.model.board.BoardId;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;

//TODO -> POSIBLEMENTE SE TENGA QUE ELIMINAR EN EL CASO DE QUE NO SE CONTEMPLE ESTE TIPO DE EVENTO
public class BoardDeletedEvent extends DomainEvent {

    private final BoardId boardId;
    private final String  boardName;

    public BoardDeletedEvent(BoardId boardId, String boardName, UserId executedBy) {
        super(executedBy);
        this.boardId   = boardId;
        this.boardName = boardName;
    }

    @Override public String  getEventType()    { return "BOARD_DELETED"; }
    @Override public BoardId getBoardId()       { return boardId; }
    @Override public String  buildDescription() {
        return "Tablero '" + boardName + "' eliminado";
    }

    public String getBoardName() { return boardName; }
}
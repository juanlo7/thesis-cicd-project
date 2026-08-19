package es.umu.fium.pds.flowboard.domain.events.board;

import es.umu.fium.pds.flowboard.domain.events.DomainEvent;
import es.umu.fium.pds.flowboard.domain.model.board.BoardId;
import es.umu.fium.pds.flowboard.domain.model.board.card.CardId;
import es.umu.fium.pds.flowboard.domain.model.board.card.SubTaskId;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;

public class SubTaskUncompletedEvent extends DomainEvent {

    private final BoardId   boardId;
    private final CardId    cardId;
    private final String    cardName;
    private final SubTaskId subTaskId;
    private final String    subTaskName;

    public SubTaskUncompletedEvent(BoardId boardId, CardId cardId, String cardName,
                                   SubTaskId subTaskId, String subTaskName, UserId executedBy) {
        super(executedBy);
        this.boardId     = boardId;
        this.cardId      = cardId;
        this.cardName    = cardName;
        this.subTaskId   = subTaskId;
        this.subTaskName = subTaskName;
    }

    @Override public String  getEventType()    { return "SUBTASK_UNCOMPLETED"; }
    @Override public BoardId getBoardId()       { return boardId; }
    @Override public String  buildDescription() {
        return "Subtarea '" + subTaskName + "' desmarcada en tarea '" + cardName + "'";
    }

    public CardId    getCardId()      { return cardId; }
    public String    getCardName()    { return cardName; }
    public SubTaskId getSubTaskId()   { return subTaskId; }
    public String    getSubTaskName() { return subTaskName; }
}
package es.umu.fium.pds.flowboard.domain.events.board;

import es.umu.fium.pds.flowboard.domain.events.DomainEvent;
import es.umu.fium.pds.flowboard.domain.model.board.BoardId;
import es.umu.fium.pds.flowboard.domain.model.board.card.CardId;
import es.umu.fium.pds.flowboard.domain.model.board.card.SubTaskId;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;

public class SubTaskUpdatedEvent extends DomainEvent {

    private final BoardId boardId;
    private final CardId cardId;
    private final String cardName;
    private final SubTaskId subTaskId;
    private final String oldSubTaskName;
    private final String newSubTaskName;

    public SubTaskUpdatedEvent(
            BoardId boardId,
            CardId cardId,
            String cardName,
            SubTaskId subTaskId,
            String oldSubTaskName,
            String newSubTaskName,
            UserId executedBy
    ) {
        super(executedBy);
        this.boardId = boardId;
        this.cardId = cardId;
        this.cardName = cardName;
        this.subTaskId = subTaskId;
        this.oldSubTaskName = oldSubTaskName;
        this.newSubTaskName = newSubTaskName;
    }

    @Override
    public String getEventType() {
        return "SUBTASK_UPDATED";
    }

    @Override
    public BoardId getBoardId() {
        return boardId;
    }

    @Override
    public String buildDescription() {
        return "Subtarea '" + oldSubTaskName + "' actualizada a '" + newSubTaskName + "' en tarea '" + cardName + "'";
    }

    public CardId getCardId() {
        return cardId;
    }

    public String getCardName() {
        return cardName;
    }

    public SubTaskId getSubTaskId() {
        return subTaskId;
    }

    public String getOldSubTaskName() {
        return oldSubTaskName;
    }

    public String getNewSubTaskName() {
        return newSubTaskName;
    }
}

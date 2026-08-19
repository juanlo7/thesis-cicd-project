package es.umu.fium.pds.flowboard.domain.events.board;

import es.umu.fium.pds.flowboard.domain.events.DomainEvent;
import es.umu.fium.pds.flowboard.domain.model.board.BoardId;
import es.umu.fium.pds.flowboard.domain.model.board.card.CardId;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;

public class CardUncompletedEvent extends DomainEvent {

    private final BoardId boardId;
    private final CardId  cardId;
    private final String  cardName;

    public CardUncompletedEvent(BoardId boardId, CardId cardId, String cardName, UserId executedBy) {
        super(executedBy);
        this.boardId  = boardId;
        this.cardId   = cardId;
        this.cardName = cardName;
    }

    @Override public String  getEventType()    { return "CARD_UNCOMPLETED"; }
    @Override public BoardId getBoardId()       { return boardId; }
    @Override public String  buildDescription() {
        return "Tarjeta '" + cardName + "' marcada como no completada";
    }

    public CardId getCardId()   { return cardId; }
    public String getCardName() { return cardName; }
}
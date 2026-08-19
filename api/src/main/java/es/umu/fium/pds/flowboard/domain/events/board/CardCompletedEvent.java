package es.umu.fium.pds.flowboard.domain.events.board;

import es.umu.fium.pds.flowboard.domain.events.DomainEvent;
import es.umu.fium.pds.flowboard.domain.model.board.BoardId;
import es.umu.fium.pds.flowboard.domain.model.board.card.CardId;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;

public class CardCompletedEvent extends DomainEvent {

    private final BoardId boardId;
    private final CardId  cardId;
    private final String  cardName;

    public CardCompletedEvent(BoardId boardId, CardId cardId, String cardName, UserId executedBy) {
        super(executedBy);
        this.boardId  = boardId;
        this.cardId   = cardId;
        this.cardName = cardName;
    }

    @Override public String  getEventType()    { return "CARD_COMPLETED"; }
    @Override public BoardId getBoardId()       { return boardId; }
    @Override public String  buildDescription() {
        return "Tarjeta '" + cardName + "' marcada como completada";
    }

    public CardId getCardId()   { return cardId; }
    public String getCardName() { return cardName; }
}
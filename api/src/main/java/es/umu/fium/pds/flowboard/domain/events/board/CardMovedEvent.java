package es.umu.fium.pds.flowboard.domain.events.board;

import es.umu.fium.pds.flowboard.domain.events.DomainEvent;
import es.umu.fium.pds.flowboard.domain.model.board.BoardId;
import es.umu.fium.pds.flowboard.domain.model.board.card.CardId;
import es.umu.fium.pds.flowboard.domain.model.board.cardlist.CardListId;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;

public class CardMovedEvent extends DomainEvent {

    private final BoardId    boardId;
    private final CardId     cardId;
    private final String     cardName;
    private final CardListId sourceListId;
    private final String     sourceListName;
    private final CardListId targetListId;
    private final String     targetListName;

    public CardMovedEvent(BoardId boardId, CardId cardId, String cardName,
                          CardListId sourceListId, String sourceListName,
                          CardListId targetListId, String targetListName,
                          UserId executedBy) {
        super(executedBy);
        this.boardId        = boardId;
        this.cardId         = cardId;
        this.cardName       = cardName;
        this.sourceListId   = sourceListId;
        this.sourceListName = sourceListName;
        this.targetListId   = targetListId;
        this.targetListName = targetListName;
    }

    @Override public String  getEventType()    { return "CARD_MOVED"; }
    @Override public BoardId getBoardId()       { return boardId; }
    @Override public String  buildDescription() {
        return "Tarjeta '" + cardName + "' movida de '" + sourceListName + "' a '" + targetListName + "'";
    }

    public CardId     getCardId()         { return cardId; }
    public String     getCardName()       { return cardName; }
    public CardListId getSourceListId()   { return sourceListId; }
    public String     getSourceListName() { return sourceListName; }
    public CardListId getTargetListId()   { return targetListId; }
    public String     getTargetListName() { return targetListName; }
}
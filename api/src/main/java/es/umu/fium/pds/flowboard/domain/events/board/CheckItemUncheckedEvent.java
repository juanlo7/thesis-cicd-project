package es.umu.fium.pds.flowboard.domain.events.board;

import es.umu.fium.pds.flowboard.domain.events.DomainEvent;
import es.umu.fium.pds.flowboard.domain.model.board.BoardId;
import es.umu.fium.pds.flowboard.domain.model.board.card.CardId;
import es.umu.fium.pds.flowboard.domain.model.board.card.CheckItemId;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;

public class CheckItemUncheckedEvent extends DomainEvent {

    private final BoardId     boardId;
    private final CardId      cardId;
    private final String      cardName;
    private final CheckItemId checkItemId;
    private final String      checkItemName;

    public CheckItemUncheckedEvent(BoardId boardId, CardId cardId, String cardName,
                                   CheckItemId checkItemId, String checkItemName, UserId executedBy) {
        super(executedBy);
        this.boardId       = boardId;
        this.cardId        = cardId;
        this.cardName      = cardName;
        this.checkItemId   = checkItemId;
        this.checkItemName = checkItemName;
    }

    @Override public String  getEventType()    { return "CHECKITEM_UNCHECKED"; }
    @Override public BoardId getBoardId()       { return boardId; }
    @Override public String  buildDescription() {
        return "Item '" + checkItemName + "' desmarcado en checklist '" + cardName + "'";
    }

    public CardId      getCardId()        { return cardId; }
    public String      getCardName()      { return cardName; }
    public CheckItemId getCheckItemId()   { return checkItemId; }
    public String      getCheckItemName() { return checkItemName; }
}
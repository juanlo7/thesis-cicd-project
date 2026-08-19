package es.umu.fium.pds.flowboard.domain.events.board;

import es.umu.fium.pds.flowboard.domain.events.DomainEvent;
import es.umu.fium.pds.flowboard.domain.model.board.BoardId;
import es.umu.fium.pds.flowboard.domain.model.board.card.CardId;
import es.umu.fium.pds.flowboard.domain.model.board.cardlist.CardListId;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;

public class CardChecklistAddedEvent extends DomainEvent {

    private final BoardId    boardId;
    private final CardId     cardId;
    private final String     cardName;
    private final CardListId listId;
    private final String     listName;

    public CardChecklistAddedEvent(BoardId boardId, CardId cardId, String cardName,
                                   CardListId listId, String listName, UserId executedBy) {
        super(executedBy);
        this.boardId  = boardId;
        this.cardId   = cardId;
        this.cardName = cardName;
        this.listId   = listId;
        this.listName = listName;
    }

    @Override public String  getEventType()    { return "CARD_CHECKLIST_ADDED"; }
    @Override public BoardId getBoardId()       { return boardId; }
    @Override public String  buildDescription() {
        return "Checklist '" + cardName + "' añadida a lista '" + listName + "'";
    }

    public CardId     getCardId()   { return cardId; }
    public String     getCardName() { return cardName; }
    public CardListId getListId()   { return listId; }
    public String     getListName() { return listName; }
}
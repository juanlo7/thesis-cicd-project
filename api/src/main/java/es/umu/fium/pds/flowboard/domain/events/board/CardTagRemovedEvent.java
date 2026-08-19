package es.umu.fium.pds.flowboard.domain.events.board;

import es.umu.fium.pds.flowboard.domain.events.DomainEvent;
import es.umu.fium.pds.flowboard.domain.model.board.BoardId;
import es.umu.fium.pds.flowboard.domain.model.board.card.CardId;
import es.umu.fium.pds.flowboard.domain.model.board.tag.TagId;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;

public class CardTagRemovedEvent extends DomainEvent {

    private final BoardId boardId;
    private final CardId  cardId;
    private final String  cardName;
    private final TagId   tagId;
    private final String  tagName;

    public CardTagRemovedEvent(BoardId boardId, CardId cardId, String cardName,
                               TagId tagId, String tagName, UserId executedBy) {
        super(executedBy);
        this.boardId  = boardId;
        this.cardId   = cardId;
        this.cardName = cardName;
        this.tagId    = tagId;
        this.tagName  = tagName;
    }

    @Override public String  getEventType()    { return "CARD_TAG_REMOVED"; }
    @Override public BoardId getBoardId()       { return boardId; }
    @Override public String  buildDescription() {
        return "Tag '" + tagName + "' eliminado de tarjeta '" + cardName + "'";
    }

    public CardId getCardId()   { return cardId; }
    public String getCardName() { return cardName; }
    public TagId  getTagId()    { return tagId; }
    public String getTagName()  { return tagName; }
}
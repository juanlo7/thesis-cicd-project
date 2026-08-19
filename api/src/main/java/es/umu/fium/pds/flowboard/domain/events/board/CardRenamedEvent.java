package es.umu.fium.pds.flowboard.domain.events.board;

import es.umu.fium.pds.flowboard.domain.events.DomainEvent;
import es.umu.fium.pds.flowboard.domain.model.board.BoardId;
import es.umu.fium.pds.flowboard.domain.model.board.card.CardId;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;

public class CardRenamedEvent extends DomainEvent {

    private final BoardId boardId;
    private final CardId  cardId;
    private final String  oldName;
    private final String  newName;

    public CardRenamedEvent(BoardId boardId, CardId cardId, String oldName, String newName, UserId executedBy) {
        super(executedBy);
        this.boardId = boardId;
        this.cardId  = cardId;
        this.oldName = oldName;
        this.newName = newName;
    }

    @Override public String  getEventType()    { return "CARD_RENAMED"; }
    @Override public BoardId getBoardId()       { return boardId; }
    @Override public String  buildDescription() {
        return "Tarjeta renombrada de '" + oldName + "' a '" + newName + "'";
    }

    public CardId getCardId()  { return cardId; }
    public String getOldName() { return oldName; }
    public String getNewName() { return newName; }
}
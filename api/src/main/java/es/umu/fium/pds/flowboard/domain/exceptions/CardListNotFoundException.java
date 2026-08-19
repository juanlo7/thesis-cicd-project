package es.umu.fium.pds.flowboard.domain.exceptions;

import es.umu.fium.pds.flowboard.domain.model.board.cardlist.CardListId;

public class CardListNotFoundException extends RuntimeException {

    private static final String MESSAGE =
            "La lista '%s' no existe en este tablero";

    public CardListNotFoundException(String listId) {
        super(String.format(MESSAGE, listId));
    }

    public CardListNotFoundException(CardListId listId) {
        super(String.format(MESSAGE, listId.value()));
    }

    public CardListNotFoundException(String listId, Exception e) {
        super(String.format(MESSAGE, listId), e);
    }

    public CardListNotFoundException(CardListId listId, Exception e) {
        super(String.format(MESSAGE, listId.value()), e);
    }
}
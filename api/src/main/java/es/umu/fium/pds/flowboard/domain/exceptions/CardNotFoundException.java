package es.umu.fium.pds.flowboard.domain.exceptions;

import es.umu.fium.pds.flowboard.domain.model.board.card.CardId;

public class CardNotFoundException extends RuntimeException {

    private static final String MESSAGE =
            "La tarjeta '%s' no existe en este tablero";

    public CardNotFoundException(String cardId) {
        super(String.format(MESSAGE, cardId));
    }

    public CardNotFoundException(CardId cardId) {
        super(String.format(MESSAGE, cardId.value()));
    }

    public CardNotFoundException(String listId, Exception e) {
        super(String.format(MESSAGE, listId), e);
    }

    public CardNotFoundException(CardId cardId, Exception e) {
        super(String.format(MESSAGE, cardId.value()), e);
    }
}
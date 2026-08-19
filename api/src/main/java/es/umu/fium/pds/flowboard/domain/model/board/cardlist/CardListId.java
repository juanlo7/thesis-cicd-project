package es.umu.fium.pds.flowboard.domain.model.board.cardlist;

import java.util.UUID;

public record CardListId(String value) {

    public static class CardListIdException extends RuntimeException {
        public CardListIdException(String mensaje) {
            super(mensaje);
        }
        public CardListIdException(String mensaje, Exception ex) {
            super(mensaje, ex);
        }
    }

    public CardListId {
        if (value == null || value.isBlank())
            throw new CardListIdException("El identificador de la lista no puede ser null o vacío");
        try {
            UUID.fromString(value);
        } catch (IllegalArgumentException e) {
            throw new CardListIdException("El identificador de la lista no tiene formato UUID válido: " + value, e);
        }
    }

    public static CardListId generate() {
        return new CardListId(UUID.randomUUID().toString());
    }

    public static CardListId of(String value) {
        return new CardListId(value);
    }
}
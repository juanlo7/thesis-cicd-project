package es.umu.fium.pds.flowboard.domain.model.board.card;

import java.util.UUID;

public record CardId(String value) {

    public static class CardIdException extends RuntimeException {
        public CardIdException(String mensaje) {
            super(mensaje);
        }
        public CardIdException(String mensaje, Exception ex) {
            super(mensaje, ex);
        }
    }

    public CardId {
        if (value == null || value.isBlank())
            throw new CardIdException("El identificador de la tarjeta no puede ser null o vacío");
        try {
            UUID.fromString(value);
        } catch (IllegalArgumentException e) {
            throw new CardIdException("El identificador de la tarjeta no tiene formato UUID válido: " + value, e);
        }
    }

    public static CardId generate() {
        return new CardId(UUID.randomUUID().toString());
    }

    public static CardId of(String value) {
        return new CardId(value);
    }
}
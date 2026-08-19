package es.umu.fium.pds.flowboard.domain.model.board.card;

import java.util.UUID;

public record CheckItemId(String value) {

    public static class CheckItemIdException extends RuntimeException {
        public CheckItemIdException(String mensaje) {
            super(mensaje);
        }
        public CheckItemIdException(String mensaje, Exception ex) {
            super(mensaje, ex);
        }
    }

    public CheckItemId {
        if (value == null || value.isBlank())
            throw new CheckItemIdException("El identificador del item no puede ser null o vacío");
        try {
            UUID.fromString(value);
        } catch (IllegalArgumentException e) {
            throw new CheckItemIdException("El identificador del item no tiene formato UUID válido: " + value, e);
        }
    }

    public static CheckItemId generate() {
        return new CheckItemId(UUID.randomUUID().toString());
    }

    public static CheckItemId of(String value) {
        return new CheckItemId(value);
    }
}
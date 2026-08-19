package es.umu.fium.pds.flowboard.domain.model.board;

import java.util.UUID;

public record BoardId(String value) {

    public static class BoardIdException extends RuntimeException {
        public BoardIdException(String mensaje) {
            super(mensaje);
        }
        public BoardIdException(String mensaje, Exception ex) {
            super(mensaje, ex);
        }
    }

    public BoardId {
        if (value == null || value.isBlank())
            throw new BoardIdException("El identificador del tablero no puede ser null o vacío");
        try {
            UUID.fromString(value);
        } catch (IllegalArgumentException e) {
            throw new BoardIdException("El identificador del tablero no tiene formato UUID válido: " + value, e);
        }
    }

    public static BoardId generate() {
        return new BoardId(UUID.randomUUID().toString());
    }

    public static BoardId of(String value) {
        return new BoardId(value);
    }

}
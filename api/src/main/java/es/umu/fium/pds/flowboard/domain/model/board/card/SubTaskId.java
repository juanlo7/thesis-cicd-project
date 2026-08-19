package es.umu.fium.pds.flowboard.domain.model.board.card;

import java.util.UUID;

public record SubTaskId(String value) {

    public static class SubTaskIdException extends RuntimeException {
        public SubTaskIdException(String mensaje) {
            super(mensaje);
        }
        public SubTaskIdException(String mensaje, Exception ex) {
            super(mensaje, ex);
        }
    }

    public SubTaskId {
        if (value == null || value.isBlank())
            throw new SubTaskIdException("El identificador de la subtarea no puede ser null o vacío");
        try {
            UUID.fromString(value);
        } catch (IllegalArgumentException e) {
            throw new SubTaskIdException("El identificador de la subtarea no tiene formato UUID válido: " + value, e);
        }
    }

    public static SubTaskId generate() {
        return new SubTaskId(UUID.randomUUID().toString());
    }

    public static SubTaskId of(String value) {
        return new SubTaskId(value);
    }
}
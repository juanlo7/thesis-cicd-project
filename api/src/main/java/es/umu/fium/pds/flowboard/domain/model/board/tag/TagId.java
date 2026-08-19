package es.umu.fium.pds.flowboard.domain.model.board.tag;

import java.util.UUID;

public record TagId(String value) {

    public static class TagIdException extends RuntimeException {
        public TagIdException(String mensaje) {
            super(mensaje);
        }
        public TagIdException(String mensaje, Exception ex) {
            super(mensaje, ex);
        }
    }

    public TagId {
        if (value == null || value.isBlank())
            throw new TagIdException("El identificador del tag no puede ser null o vacío");
        try {
            UUID.fromString(value);
        } catch (IllegalArgumentException e) {
            throw new TagIdException("El identificador del tag no tiene formato UUID válido: " + value, e);
        }
    }

    public static TagId generate() {
        return new TagId(UUID.randomUUID().toString());
    }

    public static TagId of(String value) {
        return new TagId(value);
    }
}
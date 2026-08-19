package es.umu.fium.pds.flowboard.domain.model.user;

import java.util.UUID;

public record UserId(String value) {

    public static class UserIdException extends RuntimeException {
        public UserIdException(String mensaje) {
            super(mensaje);
        }
        public UserIdException(String mensaje, Exception ex) {
            super(mensaje, ex);
        }
    }

    public UserId {
        if (value == null || value.isBlank())
            throw new UserIdException("El identificador del usuario no puede ser null o vacío");
        try {
            UUID.fromString(value);
        } catch (IllegalArgumentException e) {
            throw new UserIdException("El identificador del usuario no tiene formato UUID válido: " + value, e);
        }
    }

    public static UserId generate() {
        return new UserId(UUID.randomUUID().toString());
    }

    public static UserId of(String value) {
        return new UserId(value);
    }
}
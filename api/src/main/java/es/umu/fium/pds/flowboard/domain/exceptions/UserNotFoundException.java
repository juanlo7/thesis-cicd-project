package es.umu.fium.pds.flowboard.domain.exceptions;

/**
 * El usuario buscado no existe.
 *
 * <p>Antes este caso reutilizaba {@code EmailNotValidException}, que expresa algo distinto: que
 * una direccion no tiene formato valido. Compartir tipo obligaba a mapear ambas situaciones al
 * mismo codigo de estado, cuando una es un error de la peticion (400) y la otra un recurso que no
 * existe (404).
 */
public class UserNotFoundException extends RuntimeException {
    public UserNotFoundException(String message) {
        super(message);
    }
}

package es.umu.fium.pds.flowboard.adapters.rest;

import es.umu.fium.pds.flowboard.adapters.rest.dto.response.shared.ApiErrorResponseDTO;
import es.umu.fium.pds.flowboard.domain.exceptions.*;
import es.umu.fium.pds.flowboard.domain.model.board.BoardId;
import es.umu.fium.pds.flowboard.domain.model.board.card.CardId;
import es.umu.fium.pds.flowboard.domain.model.board.card.CheckItemId;
import es.umu.fium.pds.flowboard.domain.model.board.card.SubTaskId;
import es.umu.fium.pds.flowboard.domain.model.board.cardlist.CardListId;
import es.umu.fium.pds.flowboard.domain.model.board.tag.TagId;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.Instant;

@RestControllerAdvice
public class BoardRestExceptionHandler {
    @ExceptionHandler({
            BoardNotFoundException.class,
            CardNotFoundException.class,
            CardListNotFoundException.class,
            TagNotFoundException.class,
            UserNotFoundException.class
    })
    public ResponseEntity<ApiErrorResponseDTO> handleNotFound(RuntimeException ex, HttpServletRequest req) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ApiErrorResponseDTO(
                        Instant.now().toString(),
                        HttpStatus.NOT_FOUND.value(),
                        HttpStatus.NOT_FOUND.getReasonPhrase(),
                        ex.getMessage(),
                        req.getRequestURI()
                ));
    }

    /**
     * Tablero bloqueado. 423 y no 400, que es lo que devolvia antes.
     *
     * La peticion no es incorrecta: esta bien formada, el cliente tiene permiso y el recurso existe.
     * Lo que ocurre es que el recurso esta en un estado que no admite esa operacion, y para eso
     * existe 423 Locked. Devolver 400 lo confundia con un error del cliente y obligaba a leer el
     * mensaje para distinguir "te has equivocado al pedirlo" de "el tablero esta bloqueado", que son
     * cosas distintas y llevan a acciones distintas.
     */
    @ExceptionHandler(BoardLockedException.class)
    public ResponseEntity<ApiErrorResponseDTO> handleLocked(RuntimeException ex, HttpServletRequest req) {
        return ResponseEntity.status(HttpStatus.LOCKED)
                .body(new ApiErrorResponseDTO(
                        Instant.now().toString(),
                        HttpStatus.LOCKED.value(),
                        HttpStatus.LOCKED.getReasonPhrase(),
                        ex.getMessage(),
                        req.getRequestURI()
                ));
    }

    @ExceptionHandler({
            EmailNotValidException.class,
            IllegalArgumentException.class,
            IllegalStateException.class,
            BoardId.BoardIdException.class,
            CardId.CardIdException.class,
            CardListId.CardListIdException.class,
            TagId.TagIdException.class,
            SubTaskId.SubTaskIdException.class,
            CheckItemId.CheckItemIdException.class,
            UserId.UserIdException.class
    })
    public ResponseEntity<ApiErrorResponseDTO> handleBadRequest(RuntimeException ex, HttpServletRequest req) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ApiErrorResponseDTO(
                        Instant.now().toString(),
                        HttpStatus.BAD_REQUEST.value(),
                        HttpStatus.BAD_REQUEST.getReasonPhrase(),
                        ex.getMessage(),
                        req.getRequestURI()
                ));
    }

    /**
     * Fallo al enviar un correo (invitaciones y codigos de acceso). No es un error interno de la
     * aplicacion sino de un servicio del que depende, de ahi el 502 y no un 500: el cliente puede
     * distinguir "el sistema esta roto" de "no se ha podido entregar el correo".
     */
    @ExceptionHandler(MailException.class)
    public ResponseEntity<ApiErrorResponseDTO> handleMailFailure(MailException ex, HttpServletRequest req) {
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                .body(new ApiErrorResponseDTO(
                        Instant.now().toString(),
                        HttpStatus.BAD_GATEWAY.value(),
                        HttpStatus.BAD_GATEWAY.getReasonPhrase(),
                        "No se ha podido enviar el correo: " + ex.getMessage(),
                        req.getRequestURI()
                ));
    }

    @ExceptionHandler(SecurityException.class)
    public ResponseEntity<ApiErrorResponseDTO> handleForbidden(SecurityException ex, HttpServletRequest req) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(new ApiErrorResponseDTO(
                        Instant.now().toString(),
                        HttpStatus.FORBIDDEN.value(),
                        HttpStatus.FORBIDDEN.getReasonPhrase(),
                        ex.getMessage(),
                        req.getRequestURI()
                ));
    }

    /**
     * Ruta inexistente que no puede caer en el fallback de la SPA.
     *
     * <p>SpaWebConfig devuelve index.html para cualquier ruta que no exista, salvo bajo los
     * prefijos excluidos ({@code api/}, {@code actuator}, {@code v3/api-docs},
     * {@code swagger-ui}, {@code webjars/}), donde devuelve {@code null} a proposito para que una
     * ruta de API inexistente no responda 200 con la SPA. Ese {@code null} se traduce en una
     * {@code NoResourceFoundException} que, sin este manejador, caia en el generico de
     * {@code Exception} y salia como <strong>500</strong>.
     *
     * <p>El efecto solo era visible en los prefijos publicos y sin controlador propio
     * ({@code /webjars/**}, {@code /swagger-ui/**}, {@code /v3/api-docs}); bajo {@code /api/} y
     * {@code /actuator} las reglas de autorizacion responden 401 antes de llegar aqui. Lo destapo
     * el entorno de produccion, que desactiva SpringDoc por configuracion: al dejar de existir el
     * controlador, {@code /v3/api-docs} pasaba a devolver un 500 en lugar de un 404 limpio.
     */
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiErrorResponseDTO> handleNoResource(NoResourceFoundException ex, HttpServletRequest req) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ApiErrorResponseDTO(
                        Instant.now().toString(),
                        HttpStatus.NOT_FOUND.value(),
                        HttpStatus.NOT_FOUND.getReasonPhrase(),
                        ex.getMessage(),
                        req.getRequestURI()
                ));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponseDTO> handleUnexpected(Exception ex, HttpServletRequest req) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ApiErrorResponseDTO(
                        Instant.now().toString(),
                        HttpStatus.INTERNAL_SERVER_ERROR.value(),
                        HttpStatus.INTERNAL_SERVER_ERROR.getReasonPhrase(),
                        ex.getMessage(),
                        req.getRequestURI()
                ));
    }

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<ApiErrorResponseDTO> handleUnexpected(RuntimeException ex, HttpServletRequest req) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ApiErrorResponseDTO(
                        Instant.now().toString(),
                        HttpStatus.INTERNAL_SERVER_ERROR.value(),
                        HttpStatus.INTERNAL_SERVER_ERROR.getReasonPhrase(),
                        ex.getMessage(),
                        req.getRequestURI()
                ));
    }


}
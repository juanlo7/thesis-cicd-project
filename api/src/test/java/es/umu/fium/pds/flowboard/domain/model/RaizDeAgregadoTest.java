package es.umu.fium.pds.flowboard.domain.model;

import es.umu.fium.pds.flowboard.domain.events.DomainEvent;
import es.umu.fium.pds.flowboard.domain.events.board.BoardRenamedEvent;
import es.umu.fium.pds.flowboard.domain.model.board.BoardId;
import es.umu.fium.pds.flowboard.domain.model.board.Board;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;
import es.umu.fium.pds.flowboard.fixtures.TableroMother;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas del ciclo de vida de los eventos en la raiz de agregado.
 *
 * Es una clase de once lineas utiles, y aun asi sostiene el historial entero: si
 * pullDomainEvents no vacia la lista, cada guardado vuelve a publicar los eventos del anterior y el
 * historial se llena de duplicados; si la coleccion que devuelve fuera modificable, cualquiera
 * podria alterar lo que esta a punto de publicarse. Ninguna de las dos cosas la comprobaba nadie
 * --el mutante que borraba el clear() sobrevivia a la bateria entera--.
 */
@DisplayName("Raiz de agregado y ciclo de vida de los eventos")
class RaizDeAgregadoTest {

    private Board tablero;
    private UserId propietario;

    @BeforeEach
    void setUp() {
        propietario = UserId.generate();
        tablero = TableroMother.nuevoDe(propietario);
    }

    @Test
    void un_agregado_recien_drenado_no_tiene_eventos_pendientes() {
        assertAll(
                () -> assertFalse(tablero.hasPendingEvents()),
                () -> assertTrue(tablero.peekDomainEvents().isEmpty()));
    }

    @Test
    void registrar_un_evento_deberia_dejarlo_pendiente() {
        tablero.rename("Otro nombre", propietario);

        assertAll(
                () -> assertTrue(tablero.hasPendingEvents()),
                () -> assertEquals(1, tablero.peekDomainEvents().size()));
    }

    /** Mirar no consume: es lo que distingue peek de pull. */
    @Test
    void mirar_los_eventos_no_deberia_vaciarlos() {
        tablero.rename("Otro nombre", propietario);

        tablero.peekDomainEvents();

        assertTrue(tablero.hasPendingEvents());
    }

    @Test
    void drenar_los_eventos_deberia_devolverlos() {
        tablero.rename("Otro nombre", propietario);

        List<DomainEvent> eventos = tablero.pullDomainEvents();

        assertEquals(1, eventos.size());
    }

    /**
     * El invariante que sostiene el historial. Sin el vaciado, el servicio publicaria en cada
     * guardado cuanto se hubiera acumulado desde el principio, y cada entrada saldria repetida.
     */
    @Test
    void drenar_los_eventos_deberia_vaciar_la_lista() {
        tablero.rename("Otro nombre", propietario);

        tablero.pullDomainEvents();

        assertAll(
                () -> assertFalse(tablero.hasPendingEvents()),
                () -> assertTrue(tablero.peekDomainEvents().isEmpty()),
                () -> assertTrue(tablero.pullDomainEvents().isEmpty()));
    }

    @Test
    void los_eventos_se_conservan_en_el_orden_en_que_se_registraron() {
        tablero.rename("Uno", propietario);
        tablero.lock(propietario);
        tablero.unlock(propietario);

        List<String> tipos = tablero.pullDomainEvents().stream()
                .map(DomainEvent::getEventType).toList();

        assertEquals(List.of("BOARD_RENAMED", "BOARD_LOCKED", "BOARD_UNLOCKED"), tipos);
    }

    @Test
    void la_coleccion_que_devuelve_drenar_no_se_puede_modificar() {
        tablero.rename("Otro nombre", propietario);
        List<DomainEvent> eventos = tablero.pullDomainEvents();

        assertThrows(UnsupportedOperationException.class, eventos::clear);
    }

    @Test
    void la_coleccion_que_devuelve_mirar_tampoco_se_puede_modificar() {
        tablero.rename("Otro nombre", propietario);
        List<DomainEvent> eventos = tablero.peekDomainEvents();

        assertThrows(UnsupportedOperationException.class, eventos::clear);
    }

    @Test
    void lanza_excepcion_si_se_construye_un_evento_sin_autor() {
        BoardId id = tablero.getId();

        assertThrows(IllegalArgumentException.class,
                () -> new BoardRenamedEvent(id, "antes", "despues", null));
    }
}

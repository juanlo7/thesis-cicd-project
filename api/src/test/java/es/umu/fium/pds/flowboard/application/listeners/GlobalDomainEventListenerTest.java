package es.umu.fium.pds.flowboard.application.listeners;

import es.umu.fium.pds.flowboard.domain.events.board.BoardRenamedEvent;
import es.umu.fium.pds.flowboard.domain.events.board.CardCompletedEvent;
import es.umu.fium.pds.flowboard.domain.model.board.BoardId;
import es.umu.fium.pds.flowboard.domain.model.board.card.CardId;
import es.umu.fium.pds.flowboard.domain.model.history.GlobalHistoryEntry;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;
import es.umu.fium.pds.flowboard.domain.ports.output.persistence.GlobalHistoryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

/**
 * Pruebas del oyente que convierte cada evento de dominio en una entrada de historial.
 *
 * Es el ultimo eslabon de la cadena de eventos y no tenia ninguna prueba. Ademas se traga cualquier
 * excepcion al escribir: eso puede ser una decision razonable --que el historial no tumbe una
 * operacion de negocio que ya se ha completado-- pero mientras no este comprobado es
 * indistinguible de un fallo silencioso. Aqui queda fijado como comportamiento deliberado.
 */
@DisplayName("Oyente que escribe el historial")
class GlobalDomainEventListenerTest {

    private GlobalHistoryRepository historyRepository;
    private GlobalDomainEventListener listener;
    private BoardId tableroId;
    private UserId actor;

    @BeforeEach
    void setUp() {
        historyRepository = mock(GlobalHistoryRepository.class);
        listener = new GlobalDomainEventListener(historyRepository);
        tableroId = BoardId.generate();
        actor = UserId.generate();
    }

    @Test
    void recibir_un_evento_deberia_persistir_una_entrada_de_historial() {
        listener.onDomainEvent(new BoardRenamedEvent(tableroId, "Antes", "Despues", actor));

        verify(historyRepository, times(1)).save(any(GlobalHistoryEntry.class));
    }

    /** La entrada tiene que conservar lo que el usuario acabara leyendo en su historial. */
    @Test
    void la_entrada_deberia_conservar_el_contenido_del_evento() {
        CardCompletedEvent evento = new CardCompletedEvent(
                tableroId, CardId.generate(), "Redactar la memoria", actor);

        listener.onDomainEvent(evento);

        ArgumentCaptor<GlobalHistoryEntry> captor = ArgumentCaptor.forClass(GlobalHistoryEntry.class);
        verify(historyRepository).save(captor.capture());
        GlobalHistoryEntry entrada = captor.getValue();
        assertAll(
                () -> assertEquals("CARD_COMPLETED", entrada.getEventType()),
                () -> assertEquals(tableroId, entrada.getBoardId()),
                () -> assertEquals(actor, entrada.getExecutedBy()),
                () -> assertEquals(evento.getEventId(), entrada.getEntryId()),
                () -> assertEquals(evento.getOccurredAt(), entrada.getOccurredAt()),
                () -> assertTrue(entrada.getDescription().contains("Redactar la memoria")));
    }

    /**
     * Es el comportamiento que estaba sin comprobar: si el historial no se puede escribir, la
     * operacion de negocio --que ya termino y ya se guardo-- no debe verse arrastrada. El oyente
     * absorbe el fallo a proposito.
     */
    @Test
    void un_fallo_al_escribir_el_historial_no_deberia_propagarse() {
        doThrow(new RuntimeException("La base de datos no responde"))
                .when(historyRepository).save(any(GlobalHistoryEntry.class));

        assertDoesNotThrow(() -> listener.onDomainEvent(
                new BoardRenamedEvent(tableroId, "Antes", "Despues", actor)));
    }

    @Test
    void cada_evento_recibido_deberia_producir_su_propia_entrada() {
        listener.onDomainEvent(new BoardRenamedEvent(tableroId, "Uno", "Dos", actor));
        listener.onDomainEvent(new BoardRenamedEvent(tableroId, "Dos", "Tres", actor));

        verify(historyRepository, times(2)).save(any(GlobalHistoryEntry.class));
    }
}

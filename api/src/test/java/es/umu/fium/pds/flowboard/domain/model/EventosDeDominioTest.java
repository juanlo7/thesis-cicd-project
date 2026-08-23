package es.umu.fium.pds.flowboard.domain.model;

import es.umu.fium.pds.flowboard.domain.events.DomainEvent;
import es.umu.fium.pds.flowboard.domain.events.board.BoardCreatedEvent;
import es.umu.fium.pds.flowboard.domain.events.board.CardCompletedEvent;
import es.umu.fium.pds.flowboard.domain.events.board.CardMovedEvent;
import es.umu.fium.pds.flowboard.domain.events.board.CardUncompletedEvent;
import es.umu.fium.pds.flowboard.domain.model.board.Board;
import es.umu.fium.pds.flowboard.domain.model.board.card.CardTask;
import es.umu.fium.pds.flowboard.domain.model.board.cardlist.CardList;
import es.umu.fium.pds.flowboard.domain.model.board.cardlist.CardListId;
import es.umu.fium.pds.flowboard.domain.model.board.tag.Tag;
import es.umu.fium.pds.flowboard.domain.model.user.BoardRole;
import es.umu.fium.pds.flowboard.domain.model.user.Email;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;
import es.umu.fium.pds.flowboard.fixtures.TableroMother;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Comprueba que cada operacion del agregado registra el evento que le corresponde.
 *
 * POR QUE ESTA CLASE EXISTE
 *
 * La medicion de mutacion del dominio dejo un patron muy concreto: entre los mutantes que
 * sobrevivian, nueve consistian en <em>borrar la llamada a registerEvent</em> --en el constructor,
 * en addCard, en addTag, en addTagToCard, en removeTag, en renameTag y en recolorTag-- y la bateria
 * seguia en verde. Es decir: las pruebas comprobaban el estado resultante de cada operacion, pero
 * casi nunca que la operacion dejara constancia de si misma.
 *
 * Y el evento no es decoracion. Cada metodo mutador lo registra, el servicio lo publica tras
 * guardar y un oyente lo persiste como entrada de historial: <strong>un evento que no se registra es
 * una entrada de auditoria que no existe</strong>, y el usuario ve un historial incompleto sin que
 * nada falle.
 *
 * Lo que se comprueba no es solo que haya eventos, sino cuales, cuantos y en que orden.
 */
class EventosDeDominioTest {

    private Board tablero;
    private UserId propietario;

    @BeforeEach
    void setUp() {
        propietario = UserId.generate();
        tablero = TableroMother.nuevoDe(propietario);
    }

    /** Los tipos de los eventos pendientes, en orden de registro. */
    private List<String> tiposRegistrados() {
        return tablero.peekDomainEvents().stream().map(DomainEvent::getEventType).toList();
    }

    // ---------------------------------------------------------------------------------------

    @Nested
    @DisplayName("Al crear el tablero")
    class AlCrear {

        @Test
        void crear_un_tablero_deberia_registrar_su_evento() {
            Board recienCreado = TableroMother.conEventos(propietario);

            List<DomainEvent> eventos = recienCreado.peekDomainEvents();
            assertAll(
                    () -> assertEquals(1, eventos.size()),
                    () -> assertInstanceOf(BoardCreatedEvent.class, eventos.get(0)),
                    () -> assertEquals("BOARD_CREATED", eventos.get(0).getEventType()),
                    () -> assertEquals(recienCreado.getId(), eventos.get(0).getBoardId()),
                    () -> assertEquals(propietario, eventos.get(0).getExecutedBy()));
        }
    }

    @Nested
    @DisplayName("Al operar sobre el tablero")
    class SobreElTablero {

        @Test
        void renombrar_deberia_registrar_su_evento() {
            tablero.rename("Otro nombre", propietario);

            assertEquals(List.of("BOARD_RENAMED"), tiposRegistrados());
        }

        @Test
        void bloquear_y_desbloquear_deberian_registrar_sus_eventos_en_orden() {
            tablero.lock(propietario);
            tablero.unlock(propietario);

            assertEquals(List.of("BOARD_LOCKED", "BOARD_UNLOCKED"), tiposRegistrados());
        }
    }

    @Nested
    @DisplayName("Al operar sobre listas y tarjetas")
    class SobreListasYTarjetas {

        @Test
        void anadir_una_lista_deberia_registrar_su_evento() {
            tablero.addList(TableroMother.lista("En revisión", 5L), propietario);

            assertEquals(List.of("LIST_ADDED"), tiposRegistrados());
        }

        @Test
        void eliminar_una_lista_deberia_registrar_su_evento() {
            CardList revision = TableroMother.lista("En revisión", 5L);
            tablero.addList(revision, propietario);
            tablero.pullDomainEvents();

            tablero.removeList(revision.getId(), propietario);

            assertEquals(List.of("LIST_REMOVED"), tiposRegistrados());
        }

        @Test
        void anadir_una_tarea_deberia_registrar_su_evento() {
            TableroMother.conTarea(tablero, "Redactar la memoria");

            assertEquals(List.of("CARD_TASK_ADDED"), tiposRegistrados());
        }

        /** Los dos tipos de tarjeta registran eventos distintos, y confundirlos es facil. */
        @Test
        void anadir_una_lista_de_comprobacion_deberia_registrar_su_propio_evento() {
            TableroMother.conListaDeComprobacion(tablero, "Preparar la defensa");

            assertEquals(List.of("CARD_CHECKLIST_ADDED"), tiposRegistrados());
        }

        @Test
        void renombrar_una_tarjeta_deberia_registrar_su_evento() {
            CardTask tarea = TableroMother.conTarea(tablero, "Redactar la memoria");
            tablero.pullDomainEvents();

            tablero.renameCard(tarea.getId(), "Revisar la memoria", propietario);

            assertEquals(List.of("CARD_RENAMED"), tiposRegistrados());
        }
    }

    @Nested
    @DisplayName("Al mover una tarjeta a completadas y de vuelta")
    class AlMover {

        private CardTask tarea;
        private CardListId trabajo;
        private CardListId completadas;

        @BeforeEach
        void prepararTarjeta() {
            tarea = TableroMother.conTarea(tablero, "Redactar la memoria");
            trabajo = TableroMother.listaDeTrabajo(tablero).getId();
            completadas = TableroMother.listaDeCompletadas(tablero).getId();
            tablero.pullDomainEvents();
        }

        /**
         * Mover a completadas hace dos cosas --completa y mueve-- y tiene que dejar constancia de
         * las dos, en ese orden. Registrar solo el movimiento dejaria el historial diciendo que la
         * tarjeta cambio de sitio, pero no que se dio por terminada.
         */
        @Test
        void mover_a_completadas_deberia_registrar_completada_y_despues_movida() {
            tablero.moveCard(tarea.getId(), trabajo, completadas, propietario);

            List<DomainEvent> eventos = tablero.peekDomainEvents();
            assertAll(
                    () -> assertEquals(List.of("CARD_COMPLETED", "CARD_MOVED"), tiposRegistrados()),
                    () -> assertInstanceOf(CardCompletedEvent.class, eventos.get(0)),
                    () -> assertInstanceOf(CardMovedEvent.class, eventos.get(1)));
        }

        @Test
        void sacar_de_completadas_deberia_registrar_descompletada_y_despues_movida() {
            tablero.moveCard(tarea.getId(), trabajo, completadas, propietario);
            tablero.pullDomainEvents();

            tablero.moveCard(tarea.getId(), completadas, trabajo, propietario);

            List<DomainEvent> eventos = tablero.peekDomainEvents();
            assertAll(
                    () -> assertEquals(List.of("CARD_UNCOMPLETED", "CARD_MOVED"), tiposRegistrados()),
                    () -> assertInstanceOf(CardUncompletedEvent.class, eventos.get(0)));
        }

        @Test
        void mover_entre_listas_corrientes_deberia_registrar_solo_el_movimiento() {
            CardList revision = TableroMother.lista("En revisión", 5L);
            tablero.addList(revision, propietario);
            tablero.pullDomainEvents();

            tablero.moveCard(tarea.getId(), trabajo, revision.getId(), propietario);

            assertEquals(List.of("CARD_MOVED"), tiposRegistrados());
        }

        /** Mover a la misma lista sale por la puerta de atras: no debe registrar nada. */
        @Test
        void mover_a_la_misma_lista_no_deberia_registrar_ningun_evento() {
            tablero.moveCard(tarea.getId(), trabajo, trabajo, propietario);

            assertTrue(tiposRegistrados().isEmpty());
        }
    }

    @Nested
    @DisplayName("Al operar sobre miembros")
    class SobreMiembros {

        private final Email correo = new Email("colaborador@flowboard.test");
        private UserId colaborador;

        @BeforeEach
        void prepararColaborador() {
            colaborador = UserId.generate();
        }

        @Test
        void anadir_cambiar_de_rol_y_eliminar_deberian_registrar_sus_eventos_en_orden() {
            tablero.addMember(colaborador, BoardRole.READER, correo, propietario);
            tablero.changeMemberRole(colaborador, BoardRole.WRITER, correo, propietario);
            tablero.removeMember(colaborador, correo, propietario);

            assertEquals(
                    List.of("BOARD_MEMBER_ADDED", "BOARD_MEMBER_ROLE_CHANGED", "BOARD_MEMBER_REMOVED"),
                    tiposRegistrados());
        }
    }

    @Nested
    @DisplayName("Al operar sobre etiquetas")
    class SobreEtiquetas {

        @Test
        void anadir_una_etiqueta_deberia_registrar_su_evento() {
            TableroMother.conEtiqueta(tablero, "Urgente");

            assertEquals(List.of("TAG_ADDED"), tiposRegistrados());
        }

        @Test
        void renombrar_una_etiqueta_deberia_registrar_su_evento() {
            Tag urgente = TableroMother.conEtiqueta(tablero, "Urgente");
            tablero.pullDomainEvents();

            tablero.renameTag(urgente.id(), "Prioritaria", propietario);

            assertEquals(List.of("TAG_RENAMED"), tiposRegistrados());
        }

        @Test
        void recolorear_una_etiqueta_deberia_registrar_su_evento() {
            Tag urgente = TableroMother.conEtiqueta(tablero, "Urgente");
            tablero.pullDomainEvents();

            tablero.recolorTag(urgente.id(), "#00FF00", propietario);

            assertEquals(List.of("TAG_RECOLORED"), tiposRegistrados());
        }

        @Test
        void poner_una_etiqueta_a_una_tarjeta_deberia_registrar_su_evento() {
            CardTask tarea = TableroMother.conTarea(tablero, "Redactar la memoria");
            Tag urgente = TableroMother.conEtiqueta(tablero, "Urgente");
            tablero.pullDomainEvents();

            tablero.addTagToCard(tarea.getId(), urgente.id(), propietario);

            assertEquals(List.of("CARD_TAG_ADDED"), tiposRegistrados());
        }

        /**
         * Borrar una etiqueta puesta en tarjetas registra un evento por cada tarjeta afectada y uno
         * final por la etiqueta. Si solo se registrara el ultimo, el historial no explicaria por que
         * las tarjetas dejaron de tenerla.
         */
        @Test
        void eliminar_una_etiqueta_deberia_registrar_un_evento_por_tarjeta_y_uno_final() {
            CardTask primera = TableroMother.conTarea(tablero, "Redactar la memoria");
            CardTask segunda = TableroMother.conTarea(tablero, "Preparar la defensa");
            Tag urgente = TableroMother.conEtiqueta(tablero, "Urgente");
            tablero.addTagToCard(primera.getId(), urgente.id(), propietario);
            tablero.addTagToCard(segunda.getId(), urgente.id(), propietario);
            tablero.pullDomainEvents();

            tablero.removeTag(urgente.id(), propietario);

            assertEquals(
                    List.of("CARD_TAG_REMOVED", "CARD_TAG_REMOVED", "TAG_REMOVED"),
                    tiposRegistrados());
        }
    }

    @Nested
    @DisplayName("El contenido del evento, que es lo que acaba en el historial")
    class ElContenido {

        @Test
        void la_descripcion_del_evento_nombra_la_tarjeta_afectada() {
            CardTask tarea = TableroMother.conTarea(tablero, "Redactar la memoria");
            CardListId trabajo = TableroMother.listaDeTrabajo(tablero).getId();
            CardListId completadas = TableroMother.listaDeCompletadas(tablero).getId();
            tablero.pullDomainEvents();

            tablero.moveCard(tarea.getId(), trabajo, completadas, propietario);

            DomainEvent completada = tablero.peekDomainEvents().get(0);
            assertAll(
                    () -> assertTrue(completada.buildDescription().contains("Redactar la memoria")),
                    () -> assertEquals(tablero.getId(), completada.getBoardId()),
                    () -> assertEquals(propietario, completada.getExecutedBy()));
        }

        @Test
        void cada_evento_lleva_identificador_propio_y_momento_de_ocurrencia() {
            tablero.rename("Uno", propietario);
            tablero.rename("Dos", propietario);

            List<DomainEvent> eventos = tablero.peekDomainEvents();
            assertAll(
                    () -> assertEquals(2, eventos.size()),
                    () -> assertNotEquals(eventos.get(0).getEventId(), eventos.get(1).getEventId()),
                    () -> assertNotNull(eventos.get(0).getOccurredAt()));
        }
    }
}

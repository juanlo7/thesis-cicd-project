package es.umu.fium.pds.flowboard.application.usecases.board;

import es.umu.fium.pds.flowboard.domain.events.DomainEvent;
import es.umu.fium.pds.flowboard.domain.exceptions.BoardNotFoundException;
import es.umu.fium.pds.flowboard.domain.model.board.Board;
import es.umu.fium.pds.flowboard.domain.model.board.BoardId;
import es.umu.fium.pds.flowboard.domain.model.board.card.CardChecklist;
import es.umu.fium.pds.flowboard.domain.model.board.card.CardTask;
import es.umu.fium.pds.flowboard.domain.model.board.card.CheckItem;
import es.umu.fium.pds.flowboard.domain.model.board.card.CheckItemId;
import es.umu.fium.pds.flowboard.domain.model.board.card.SubTask;
import es.umu.fium.pds.flowboard.domain.model.board.card.SubTaskId;
import es.umu.fium.pds.flowboard.domain.model.board.cardlist.CardListId;
import es.umu.fium.pds.flowboard.domain.model.board.tag.Tag;
import es.umu.fium.pds.flowboard.domain.model.board.tag.TagId;
import es.umu.fium.pds.flowboard.domain.model.user.Email;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;
import es.umu.fium.pds.flowboard.domain.ports.input.board.commands.AddCheckItemCommand;
import es.umu.fium.pds.flowboard.domain.ports.input.board.commands.AddSubTaskCommand;
import es.umu.fium.pds.flowboard.domain.ports.input.board.commands.AddTagCommand;
import es.umu.fium.pds.flowboard.domain.ports.input.board.commands.AddTagToCardCommand;
import es.umu.fium.pds.flowboard.domain.ports.input.board.commands.ChangeCardDescriptionCommand;
import es.umu.fium.pds.flowboard.domain.ports.input.board.commands.CreateBoardCommand;
import es.umu.fium.pds.flowboard.domain.ports.input.board.commands.DeleteBoardCommand;
import es.umu.fium.pds.flowboard.domain.ports.input.board.commands.LockBoardCommand;
import es.umu.fium.pds.flowboard.domain.ports.input.board.commands.MoveCardCommand;
import es.umu.fium.pds.flowboard.domain.ports.input.board.commands.RecolorTagCommand;
import es.umu.fium.pds.flowboard.domain.ports.input.board.commands.RemoveTagCommand;
import es.umu.fium.pds.flowboard.domain.ports.input.board.commands.RenameCardCommand;
import es.umu.fium.pds.flowboard.domain.ports.input.board.commands.RenameTagCommand;
import es.umu.fium.pds.flowboard.domain.ports.output.external.MailSender;
import es.umu.fium.pds.flowboard.domain.ports.output.persistence.BoardRepository;
import es.umu.fium.pds.flowboard.fixtures.TableroMother;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.ClassOrderer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestClassOrder;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Pruebas del caso de uso, no del dominio.
 *
 * Lo que le corresponde a esta capa es la orquestacion: cargar el agregado, invocar el metodo de
 * dominio, guardar y publicar los eventos que ese metodo haya registrado. Las reglas de negocio se
 * comprueban en las pruebas del dominio, que no necesitan dobles de prueba.
 *
 * Los eventos se capturan con {@link ArgumentCaptor} y se comprueba CUAL se publico. La version
 * anterior se conformaba con {@code verify(publisher, atLeastOnce()).publishEvent(any())}, que pasa
 * igual si se publica el evento correcto, uno equivocado o quince de mas.
 */
@TestClassOrder(ClassOrderer.OrderAnnotation.class)
class BoardServiceImplTest {

    private BoardRepository boardRepository;
    private ApplicationEventPublisherDoble eventPublisher;
    private BoardServiceImpl boardService;

    private Board tablero;
    private UserId propietario;
    private CardListId trabajo;

    @BeforeEach
    void setUp() {
        boardRepository = mock(BoardRepository.class);
        eventPublisher = new ApplicationEventPublisherDoble();
        boardService = new BoardServiceImpl(boardRepository, eventPublisher.publicador(), mock(MailSender.class));

        propietario = UserId.generate();
        tablero = TableroMother.nuevoDe(propietario);
        trabajo = TableroMother.listaDeTrabajo(tablero).getId();
    }

    /** El repositorio encuentra el tablero y devuelve lo que se le guarda. */
    private void elRepositorioEncuentra(Board board) {
        when(boardRepository.findById(board.getId())).thenReturn(Optional.of(board));
        when(boardRepository.save(any(Board.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    /** Envoltorio minimo sobre el publicador, para no repetir el captor en cada prueba. */
    private static final class ApplicationEventPublisherDoble {
        private final org.springframework.context.ApplicationEventPublisher delegado =
                mock(org.springframework.context.ApplicationEventPublisher.class);

        org.springframework.context.ApplicationEventPublisher publicador() {
            return delegado;
        }

        List<String> tiposPublicados() {
            ArgumentCaptor<DomainEvent> captor = ArgumentCaptor.forClass(DomainEvent.class);
            verify(delegado, org.mockito.Mockito.atLeast(0)).publishEvent(captor.capture());
            return captor.getAllValues().stream().map(DomainEvent::getEventType).toList();
        }

        void noPublicoNada() {
            verify(delegado, never()).publishEvent(any());
        }
    }

    // ---------------------------------------------------------------------------------------

    @Nested
    @DisplayName("Al crear y eliminar tableros")
    @Order(1)
    class CuandoSeCreaOElimina {

        @Test
        void crear_un_tablero_deberia_guardarlo_y_publicar_su_evento() {
            when(boardRepository.save(any(Board.class))).thenAnswer(inv -> inv.getArgument(0));

            Board creado = boardService.createBoard(new CreateBoardCommand(
                    "Trabajo de fin de grado", propietario, new Email("ana@flowboard.test"),
                    "Completadas", "Por hacer", 20L, 50L));

            assertAll(
                    () -> assertEquals("Trabajo de fin de grado", creado.getName()),
                    () -> assertEquals(List.of("BOARD_CREATED"), eventPublisher.tiposPublicados()),
                    () -> verify(boardRepository, times(1)).save(any(Board.class)));
        }

        /**
         * deleteBoard es el unico caso de uso que publica su evento directamente en vez de drenarlo
         * del agregado --el tablero ya no existe cuando toca publicarlo--. Esa asimetria no la
         * comprobaba nadie.
         */
        @Test
        void eliminar_un_tablero_deberia_borrarlo_y_publicar_su_evento() {
            elRepositorioEncuentra(tablero);

            boardService.deleteBoard(new DeleteBoardCommand(tablero.getId(), propietario));

            assertAll(
                    () -> assertEquals(List.of("BOARD_DELETED"), eventPublisher.tiposPublicados()),
                    () -> verify(boardRepository, times(1)).delete(tablero));
        }

        @Test
        void lanza_excepcion_si_el_tablero_no_existe() {
            BoardId inexistente = BoardId.generate();
            when(boardRepository.findById(inexistente)).thenReturn(Optional.empty());

            RenameTagCommand orden = new RenameTagCommand(
                    inexistente, TagId.generate(), "X", propietario);

            assertThrows(BoardNotFoundException.class, () -> boardService.renameTag(orden));

            assertAll(
                    () -> verify(boardRepository, never()).save(any(Board.class)),
                    eventPublisher::noPublicoNada);
        }
    }

    // ---------------------------------------------------------------------------------------

    @Nested
    @DisplayName("Al operar sobre tarjetas")
    @Order(2)
    class CuandoSeOperaSobreTarjetas {

        private CardTask tarea;

        @BeforeEach
        void prepararTarjeta() {
            tarea = TableroMother.conTarea(tablero, "Redactar la memoria");
            tablero.pullDomainEvents();
            elRepositorioEncuentra(tablero);
        }

        @Test
        void renombrar_una_tarjeta_deberia_guardar_y_publicar_su_evento() {
            Board devuelto = boardService.renameCard(new RenameCardCommand(
                    tablero.getId(), tarea.getId(), "Revisar la memoria", propietario));

            assertAll(
                    () -> assertEquals("Revisar la memoria", nombreDeLaTarjeta(devuelto)),
                    () -> assertEquals(List.of("CARD_RENAMED"), eventPublisher.tiposPublicados()),
                    () -> verify(boardRepository, times(1)).save(tablero));
        }

        @Test
        void cambiar_la_descripcion_deberia_guardar_y_publicar_su_evento() {
            boardService.changeCardDescription(new ChangeCardDescriptionCommand(
                    tablero.getId(), tarea.getId(), "Nueva descripcion", propietario));

            assertAll(
                    () -> assertEquals("Nueva descripcion", tarea.getDescription()),
                    () -> assertEquals(List.of("CARD_DESCRIPTION_CHANGED"),
                            eventPublisher.tiposPublicados()),
                    () -> verify(boardRepository, times(1)).save(tablero));
        }

        /**
         * Mover a completadas publica DOS eventos, y el caso de uso tiene que sacarlos los dos: si
         * drenara solo el primero, el historial perderia la mitad de lo ocurrido.
         */
        @Test
        void mover_a_completadas_deberia_publicar_los_dos_eventos_que_registra_el_dominio() {
            CardListId completadas = TableroMother.listaDeCompletadas(tablero).getId();

            boardService.moveCard(new MoveCardCommand(
                    tablero.getId(), tarea.getId(), trabajo, completadas, propietario));

            assertEquals(List.of("CARD_COMPLETED", "CARD_MOVED"), eventPublisher.tiposPublicados());
        }

        private String nombreDeLaTarjeta(Board board) {
            return board.getLists().stream()
                    .flatMap(l -> l.getCards().stream())
                    .filter(c -> c.getId().equals(tarea.getId()))
                    .findFirst().orElseThrow().getName();
        }
    }

    // ---------------------------------------------------------------------------------------

    @Nested
    @DisplayName("Al operar sobre subtareas e items de comprobacion")
    @Order(3)
    class CuandoSeOperaSobreElContenido {

        @Test
        void anadir_una_subtarea_a_una_tarea_deberia_guardar_y_publicar_su_evento() {
            CardTask tarea = TableroMother.conTarea(tablero, "Redactar la memoria");
            tablero.pullDomainEvents();
            elRepositorioEncuentra(tablero);
            SubTask subtarea = new SubTask(SubTaskId.generate(), "Buscar fuentes", "");

            boardService.addSubTask(new AddSubTaskCommand(
                    tablero.getId(), tarea.getId(), subtarea, propietario));

            assertAll(
                    () -> assertEquals(1, tarea.getSubTasks().size()),
                    () -> assertEquals(List.of("SUBTASK_ADDED"), eventPublisher.tiposPublicados()),
                    () -> verify(boardRepository, times(1)).save(tablero));
        }

        /** Si el dominio rechaza la operacion, no debe quedar rastro: ni guardado ni evento. */
        @Test
        void anadir_una_subtarea_a_una_lista_de_comprobacion_deberia_fallar_sin_guardar() {
            CardChecklist checklist = TableroMother.conListaDeComprobacion(tablero, "Preparar defensa");
            tablero.pullDomainEvents();
            when(boardRepository.findById(tablero.getId())).thenReturn(Optional.of(tablero));
            SubTask subtarea = new SubTask(SubTaskId.generate(), "Imprimir", "");

            AddSubTaskCommand orden = new AddSubTaskCommand(
                    tablero.getId(), checklist.getId(), subtarea, propietario);

            assertThrows(IllegalStateException.class, () -> boardService.addSubTask(orden));

            assertAll(
                    () -> verify(boardRepository, never()).save(any(Board.class)),
                    eventPublisher::noPublicoNada);
        }

        @Test
        void anadir_un_item_a_una_lista_de_comprobacion_deberia_guardar_y_publicar_su_evento() {
            CardChecklist checklist = TableroMother.conListaDeComprobacion(tablero, "Preparar defensa");
            tablero.pullDomainEvents();
            elRepositorioEncuentra(tablero);
            CheckItem item = new CheckItem(CheckItemId.generate(), "Imprimir");

            boardService.addCheckItem(new AddCheckItemCommand(
                    tablero.getId(), checklist.getId(), item, propietario));

            assertAll(
                    () -> assertEquals(1, checklist.getCheckItems().size()),
                    () -> assertEquals(List.of("CHECKITEM_ADDED"), eventPublisher.tiposPublicados()),
                    () -> verify(boardRepository, times(1)).save(tablero));
        }
    }

    // ---------------------------------------------------------------------------------------

    @Nested
    @DisplayName("Al operar sobre etiquetas")
    @Order(4)
    class CuandoSeOperaSobreEtiquetas {

        private Tag urgente;

        @BeforeEach
        void prepararEtiqueta() {
            urgente = Tag.create("Urgente", "#112233");
            elRepositorioEncuentra(tablero);
        }

        @Test
        void anadir_una_etiqueta_deberia_guardar_y_publicar_su_evento() {
            boardService.addTag(new AddTagCommand(tablero.getId(), urgente, propietario));

            assertAll(
                    () -> assertEquals(1, tablero.getTags().size()),
                    () -> assertEquals(List.of("TAG_ADDED"), eventPublisher.tiposPublicados()),
                    () -> verify(boardRepository, times(1)).save(tablero));
        }

        @Test
        void poner_una_etiqueta_a_una_tarjeta_deberia_guardar_y_publicar_su_evento() {
            CardTask tarea = TableroMother.conTarea(tablero, "Redactar la memoria");
            tablero.addTag(urgente, propietario);
            tablero.pullDomainEvents();

            boardService.addTagToCard(new AddTagToCardCommand(
                    tablero.getId(), tarea.getId(), urgente.id(), propietario));

            assertAll(
                    () -> assertTrue(tarea.getTags().contains(urgente.id())),
                    () -> assertEquals(List.of("CARD_TAG_ADDED"), eventPublisher.tiposPublicados()));
        }

        @Test
        void eliminar_una_etiqueta_deberia_quitarla_tambien_de_las_tarjetas() {
            CardTask tarea = TableroMother.conTarea(tablero, "Redactar la memoria");
            tablero.addTag(urgente, propietario);
            tablero.addTagToCard(tarea.getId(), urgente.id(), propietario);
            tablero.pullDomainEvents();

            boardService.removeTag(new RemoveTagCommand(tablero.getId(), urgente.id(), propietario));

            assertAll(
                    () -> assertFalse(tarea.getTags().contains(urgente.id())),
                    () -> assertTrue(tablero.getTags().isEmpty()),
                    () -> assertEquals(List.of("CARD_TAG_REMOVED", "TAG_REMOVED"),
                            eventPublisher.tiposPublicados()));
        }

        @Test
        void renombrar_una_etiqueta_deberia_guardar_y_publicar_su_evento() {
            tablero.addTag(urgente, propietario);
            tablero.pullDomainEvents();

            boardService.renameTag(new RenameTagCommand(
                    tablero.getId(), urgente.id(), "Prioritaria", propietario));

            assertAll(
                    () -> assertEquals("Prioritaria", tablero.getTags().get(0).name()),
                    () -> assertEquals(List.of("TAG_RENAMED"), eventPublisher.tiposPublicados()));
        }

        @Test
        void recolorear_una_etiqueta_deberia_guardar_y_publicar_su_evento() {
            tablero.addTag(urgente, propietario);
            tablero.pullDomainEvents();

            boardService.recolorTag(new RecolorTagCommand(
                    tablero.getId(), urgente.id(), "#AABBCC", propietario));

            assertAll(
                    () -> assertEquals("#AABBCC", tablero.getTags().get(0).colorHex().value()),
                    () -> assertEquals(List.of("TAG_RECOLORED"), eventPublisher.tiposPublicados()));
        }
    }

    // ---------------------------------------------------------------------------------------

    @Nested
    @DisplayName("Al bloquear el tablero")
    @Order(5)
    class CuandoSeBloquea {

        @Test
        void bloquear_deberia_guardar_y_publicar_su_evento() {
            elRepositorioEncuentra(tablero);

            boardService.lockBoard(new LockBoardCommand(tablero.getId(), propietario));

            assertAll(
                    () -> assertEquals(List.of("BOARD_LOCKED"), eventPublisher.tiposPublicados()),
                    () -> verify(boardRepository, times(1)).save(tablero));
        }
    }
}

package es.umu.fium.pds.flowboard.application.usecases.board;

import es.umu.fium.pds.flowboard.domain.events.DomainEvent;
import es.umu.fium.pds.flowboard.domain.exceptions.BoardNotFoundException;
import es.umu.fium.pds.flowboard.domain.model.board.Board;
import es.umu.fium.pds.flowboard.domain.model.board.BoardId;
import es.umu.fium.pds.flowboard.domain.model.board.card.*;
import es.umu.fium.pds.flowboard.domain.model.board.cardlist.CardListId;
import es.umu.fium.pds.flowboard.domain.model.board.tag.Tag;
import es.umu.fium.pds.flowboard.domain.model.board.tag.TagId;
import es.umu.fium.pds.flowboard.domain.model.user.Email;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;
import es.umu.fium.pds.flowboard.domain.ports.input.board.commands.*;
import es.umu.fium.pds.flowboard.domain.ports.output.external.MailSender;
import es.umu.fium.pds.flowboard.domain.ports.output.persistence.BoardRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class BoardServiceImplTest {
    private BoardRepository boardRepository;
    private ApplicationEventPublisher eventPublisher;
    private BoardServiceImpl boardService;

    @BeforeEach
    void setup() {
        boardRepository = mock(BoardRepository.class);
        eventPublisher = mock(ApplicationEventPublisher.class);
        MailSender mailSender = mock(MailSender.class);
        boardService = new BoardServiceImpl(boardRepository, eventPublisher, mailSender);
    }

    @Test
    void renameCard_ok_guardaYPublicaEventos() {
        Board board = newBoard();
        UserId actor = board.getOwnerId();
        CardTask task = new CardTask(CardId.generate(), board.getId(), "Task A", "Desc A");
        CardListId listId = firstDroppableListId(board);
        board.addCard(task, listId, actor);
        board.pullDomainEvents(); // limpiamos eventos previos al caso bajo prueba
        stubBoardFound(board);
        Board result = boardService.renameCard(
                new RenameCardCommand(board.getId(), task.getId(), "Task Renamed", actor)
        );
        assertNotNull(result);
        assertEquals("Task Renamed", task.getName());
        verify(boardRepository, times(1)).save(board);
        verify(eventPublisher, atLeastOnce()).publishEvent(any(DomainEvent.class));
    }

    @Test
    void changeCardDescription_ok_guardaYPublicaEventos() {
        Board board = newBoard();
        UserId actor = board.getOwnerId();
        CardTask task = new CardTask(CardId.generate(), board.getId(), "Task B", "Desc B");
        CardListId listId = firstDroppableListId(board);
        board.addCard(task, listId, actor);
        board.pullDomainEvents();
        stubBoardFound(board);
        boardService.changeCardDescription(
                new ChangeCardDescriptionCommand(board.getId(), task.getId(), "Nueva descripcion", actor)
        );
        assertEquals("Nueva descripcion", task.getDescription());
        verify(boardRepository, times(1)).save(board);
        verify(eventPublisher, atLeastOnce()).publishEvent(any(DomainEvent.class));
    }

    @Test
    void addSubTask_enCardTask_ok() {
        Board board = newBoard();
        UserId actor = board.getOwnerId();
        CardTask task = new CardTask(CardId.generate(), board.getId(), "Task C", "Desc C");
        CardListId listId = firstDroppableListId(board);
        board.addCard(task, listId, actor);
        board.pullDomainEvents();
        SubTask subTask = new SubTask(SubTaskId.generate(), "Sub 1", "Sub desc");
        stubBoardFound(board);
        boardService.addSubTask(
                new AddSubTaskCommand(board.getId(), task.getId(), subTask, actor)
        );
        assertEquals(1, task.getSubTasks().size());
        assertEquals(subTask.getId(), task.getSubTasks().get(0).getId());
        verify(boardRepository, times(1)).save(board);
        verify(eventPublisher, atLeastOnce()).publishEvent(any(DomainEvent.class));
    }

    @Test
    void addSubTask_enChecklist_fallaYNoGuarda() {
        Board board = newBoard();
        UserId actor = board.getOwnerId();
        CardChecklist checklist = new CardChecklist(CardId.generate(), board.getId(), "Checklist A", "Desc");
        CardListId listId = firstDroppableListId(board);
        board.addCard(checklist, listId, actor);
        board.pullDomainEvents();
        SubTask subTask = new SubTask(SubTaskId.generate(), "Sub X", "Desc X");
        when(boardRepository.findById(board.getId())).thenReturn(Optional.of(board));
        assertThrows(IllegalStateException.class, () ->
                boardService.addSubTask(new AddSubTaskCommand(board.getId(), checklist.getId(), subTask, actor))
        );
        verify(boardRepository, never()).save(any(Board.class));
    }

    @Test
    void addCheckItem_enChecklist_ok() {
        Board board = newBoard();
        UserId actor = board.getOwnerId();
        CardChecklist checklist = new CardChecklist(CardId.generate(), board.getId(), "Checklist B", "Desc");
        CardListId listId = firstDroppableListId(board);
        board.addCard(checklist, listId, actor);
        board.pullDomainEvents();
        CheckItem checkItem = new CheckItem(CheckItemId.generate(), "Item 1");
        stubBoardFound(board);
        boardService.addCheckItem(
                new AddCheckItemCommand(board.getId(), checklist.getId(), checkItem, actor)
        );
        assertEquals(1, checklist.getCheckItems().size());
        assertEquals(checkItem.getId(), checklist.getCheckItems().get(0).getId());
        verify(boardRepository, times(1)).save(board);
        verify(eventPublisher, atLeastOnce()).publishEvent(any(DomainEvent.class));
    }

    @Test
    void addTagToCard_y_removeTag_ok() {
        Board board = newBoard();
        UserId actor = board.getOwnerId();
        CardTask task = new CardTask(CardId.generate(), board.getId(), "Task D", "Desc D");
        CardListId listId = firstDroppableListId(board);
        board.addCard(task, listId, actor);
        board.pullDomainEvents();
        Tag tag = Tag.create("Backend", "#112233");
        stubBoardFound(board);
        boardService.addTag(new AddTagCommand(board.getId(), tag, actor));
        board.pullDomainEvents(); // dejamos limpio para la siguiente operación
        boardService.addTagToCard(new AddTagToCardCommand(board.getId(), task.getId(), tag.id(), actor));
        assertTrue(task.getTags().contains(tag.id()));
        board.pullDomainEvents();
        boardService.removeTag(new RemoveTagCommand(board.getId(), tag.id(), actor));
        assertFalse(task.getTags().contains(tag.id()));
        assertTrue(board.getTags().stream().noneMatch(t -> t.id().equals(tag.id())));
        verify(boardRepository, times(3)).save(board);
        verify(eventPublisher, atLeastOnce()).publishEvent(any(DomainEvent.class));
    }

    @Test
    void renameTag_y_recolorTag_ok() {
        Board board = newBoard();
        UserId actor = board.getOwnerId();
        Tag tag = Tag.create("Ops", "#445566");
        stubBoardFound(board);
        boardService.addTag(new AddTagCommand(board.getId(), tag, actor));
        board.pullDomainEvents();
        boardService.renameTag(new RenameTagCommand(board.getId(), tag.id(), "Operations", actor));
        board.pullDomainEvents();
        boardService.recolorTag(new RecolorTagCommand(board.getId(), tag.id(), "#AABBCC", actor));
        Tag updated = board.getTags().stream()
                .filter(t -> t.id().equals(tag.id()))
                .findFirst()
                .orElseThrow();
        assertEquals("Operations", updated.name());
        assertEquals("#AABBCC", updated.colorHex().value());
        verify(boardRepository, times(3)).save(board);
        verify(eventPublisher, atLeastOnce()).publishEvent(any(DomainEvent.class));
    }

    @Test
    void boardNotFound_lanzaExcepcion() {
        BoardId missing = BoardId.generate();
        UserId actor = UserId.generate();
        when(boardRepository.findById(missing)).thenReturn(Optional.empty());
        assertThrows(BoardNotFoundException.class, () ->
                boardService.renameTag(new RenameTagCommand(missing, TagId.generate(), "X", actor))
        );
        verify(boardRepository, never()).save(any(Board.class));
        verify(eventPublisher, never()).publishEvent(any());
    }

    private void stubBoardFound(Board board) {
        when(boardRepository.findById(board.getId())).thenReturn(Optional.of(board));
        when(boardRepository.save(any(Board.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    private Board newBoard() {
        Board board = new Board(
                BoardId.generate(),
                "Board Test",
                UserId.generate(),
                new Email("owner@test.com"),
                "Done",
                "Todo",
                20L,
                50L
        );
        board.pullDomainEvents(); // limpiamos BoardCreatedEvent inicial
        return board;
    }

    private CardListId firstDroppableListId(Board board) {
        return board.getLists().stream()
                .filter(list -> !list.isUndroppable())
                .findFirst()
                .orElseThrow()
                .getId();
    }
}

package es.umu.fium.pds.flowboard.client.model.service;

import es.umu.fium.pds.flowboard.client.core.Api.ApiClient;
import es.umu.fium.pds.flowboard.client.model.Entities.Board;
import es.umu.fium.pds.flowboard.client.model.dto.CreateBoardRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BoardServiceTest {

    @Mock
    private ApiClient apiClient;

    private BoardService boardService;

    @BeforeEach
    void setUp() {
        boardService = new BoardService(apiClient);
    }

    @Test
    void getMyBoards_DevuelveArrayDeTableros() {
        Board board1 = new Board("1", "Board 1", "ACTIVE", "owner1", Collections.emptyList(), Collections.emptyList(), Collections.emptyList());
        Board board2 = new Board("2", "Board 2", "ACTIVE", "owner1", Collections.emptyList(), Collections.emptyList(), Collections.emptyList());
        Board[] mockBoards = {board1, board2};

        when(apiClient.get("/app/v1/boards", Board[].class))
                .thenReturn(CompletableFuture.completedFuture(mockBoards));

        Board[] result = boardService.getMyBoards().join();

        assertArrayEquals(mockBoards, result);
        assertEquals(2, result.length);
        assertEquals("Board 1", result[0].name());
    }

    @Test
    void getBoardById_DevuelveUnTableroConcreto() {
        String boardId = "test-board-id";
        Board mockBoard = new Board(boardId, "Test Board", "ACTIVE", "owner", Collections.emptyList(), Collections.emptyList(), Collections.emptyList());

        when(apiClient.get("/app/v1/boards/" + boardId, Board.class))
                .thenReturn(CompletableFuture.completedFuture(mockBoard));

        Board result = boardService.getBoardById(boardId).join();

        assertEquals(mockBoard, result);
        assertEquals(boardId, result.id());
        assertEquals("Test Board", result.name());
    }

    @Test
    void createBoard_CreaTableroYDevuelveCadenaVacia() {
        Board mockBoard = new Board("1", "Nuevo Tablero", "ACTIVE", "owner", Collections.emptyList(), Collections.emptyList(), Collections.emptyList());

        when(apiClient.post(eq("/app/v1/boards"), any(CreateBoardRequest.class), eq(Board.class)))
                .thenReturn(CompletableFuture.completedFuture(mockBoard));

        String result = boardService.createBoard("Nuevo Tablero", "To Do", "Done", 50L, 20L).join();

        assertEquals("", result);
    }
}

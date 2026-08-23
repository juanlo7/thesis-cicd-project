package es.umu.fium.pds.flowboard.adapters.rest;
import com.fasterxml.jackson.databind.ObjectMapper;
import es.umu.fium.pds.flowboard.adapters.rest.mappers.board.TaggedCardRestMapper;
import es.umu.fium.pds.flowboard.adapters.rest.mappers.board.BoardCommandMapper;
import es.umu.fium.pds.flowboard.adapters.rest.mappers.board.BoardRestMapper;
import es.umu.fium.pds.flowboard.adapters.rest.mappers.board.CardRestMapper;
import es.umu.fium.pds.flowboard.adapters.rest.mappers.history.HistoryRestMapper;
import es.umu.fium.pds.flowboard.domain.model.board.Board;
import es.umu.fium.pds.flowboard.domain.model.board.BoardId;
import es.umu.fium.pds.flowboard.domain.model.board.card.CardId;
import es.umu.fium.pds.flowboard.domain.model.board.card.CardTask;
import es.umu.fium.pds.flowboard.domain.ports.input.board.TaggedCardResult;
import es.umu.fium.pds.flowboard.domain.model.user.Email;
import es.umu.fium.pds.flowboard.domain.model.user.User;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;
import es.umu.fium.pds.flowboard.domain.ports.input.auth.JwtService;
import es.umu.fium.pds.flowboard.domain.ports.input.board.BoardService;
import es.umu.fium.pds.flowboard.domain.ports.input.history.HistoryService;
import es.umu.fium.pds.flowboard.domain.ports.output.persistence.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
class BoardEndpointTest {
    private HistoryService historyService;
    private BoardService boardService;
    private JwtService jwtService;
    private UserRepository userRepository;
    private MockMvc mockMvc;
    private ObjectMapper objectMapper;
    private User currentUser;
    private String authHeaderValue;
    @BeforeEach
    void setUp() {
        boardService = mock(BoardService.class);
        historyService = mock(HistoryService.class);
        jwtService = mock(JwtService.class);
        userRepository = mock(UserRepository.class);
        BoardRestMapper boardRestMapper = new BoardRestMapper(new CardRestMapper(), userRepository);
        BoardCommandMapper boardCommandMapper = new BoardCommandMapper();
        TaggedCardRestMapper taggedCardRestMapper = new TaggedCardRestMapper(new CardRestMapper());
        HistoryRestMapper historyRestMapper = mock(HistoryRestMapper.class);
        BoardEndpoint endpoint = new BoardEndpoint(
                boardService,
                jwtService,
                userRepository,
                boardRestMapper,
                boardCommandMapper,
                taggedCardRestMapper,
                historyService,
                historyRestMapper
        );
        mockMvc = MockMvcBuilders.standaloneSetup(endpoint)
                .setControllerAdvice(new BoardRestExceptionHandler())
                .build();
        objectMapper = new ObjectMapper();
        currentUser = new User("juan", "juan@test.com", "hash", true);
        authHeaderValue = "Bearer token-test";
        when(jwtService.extractEmail("token-test")).thenReturn("juan@test.com");
        when(userRepository.findByEmail("juan@test.com")).thenReturn(currentUser);
    }
    @Test
    void listar_mis_tableros_deberia_responder_200() throws Exception {
        Board board = newBoardOwnedBy(currentUser.getId(), "Board A");
        when(boardService.getBoardsByUser(currentUser.getId())).thenReturn(List.of(board));
        mockMvc.perform(get("/api/app/v1/boards")
                        .header(HttpHeaders.AUTHORIZATION, authHeaderValue))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(board.getId().value()))
                .andExpect(jsonPath("$[0].name").value("Board A"));
    }
    @Test
    void consultar_un_tablero_ajeno_deberia_responder_403() throws Exception {
        UserId owner = UserId.generate();
        Board board = newBoardOwnedBy(owner, "Private Board");
        String boardId = board.getId().value();
        when(boardService.getBoard(BoardId.of(boardId))).thenReturn(board);
        mockMvc.perform(get("/api/app/v1/boards/{boardId}", boardId)
                        .header(HttpHeaders.AUTHORIZATION, authHeaderValue))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.error").value("Forbidden"));
    }
    @Test
    void crear_un_tablero_deberia_responder_201() throws Exception {
        Board created = newBoardOwnedBy(currentUser.getId(), "Nuevo Board");
        when(boardService.createBoard(any())).thenReturn(created);
        String body = """
                {
                  "name": "Nuevo Board",
                  "finishedListTitle": "Done",
                  "defaultListTitle": "To Do",
                  "finishedListMaxSize": 20,
                  "defaultListMaxSize": 50
                }
                """;
        mockMvc.perform(post("/api/app/v1/boards")
                        .header(HttpHeaders.AUTHORIZATION, authHeaderValue)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(created.getId().value()))
                .andExpect(jsonPath("$.name").value("Nuevo Board"));
    }
    @Test
    void eliminar_un_tablero_sin_ser_propietario_deberia_responder_403() throws Exception {
        Board board = newBoardOwnedBy(UserId.generate(), "Other Board");
        String boardId = board.getId().value();
        when(boardService.getBoard(BoardId.of(boardId))).thenReturn(board);
        mockMvc.perform(delete("/api/app/v1/boards/{boardId}", boardId)
                        .header(HttpHeaders.AUTHORIZATION, authHeaderValue))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }
    @Test
    void anadir_una_lista_deberia_responder_201() throws Exception {
        Board board = newBoardOwnedBy(currentUser.getId(), "Board List");
        String boardId = board.getId().value();
        when(boardService.getBoard(BoardId.of(boardId))).thenReturn(board);
        when(boardService.addList(any())).thenReturn(board);
        String body = """
                {
                  "name": "In progress",
                  "maxSize": 100
                }
                """;
        mockMvc.perform(post("/api/app/v1/boards/{boardId}/lists", boardId)
                        .header(HttpHeaders.AUTHORIZATION, authHeaderValue)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(boardId));
    }
    @Test
    void mover_una_tarjeta_deberia_responder_200() throws Exception {
        Board board = newBoardOwnedBy(currentUser.getId(), "Board Move");
        String boardId = board.getId().value();
        String cardId = CardId.generate().value();
        when(boardService.getBoard(BoardId.of(boardId))).thenReturn(board);
        when(boardService.moveCard(any())).thenReturn(board);
        String body = """
                {
                  "sourceListId": "550e8400-e29b-41d4-a716-446655440010",
                  "targetListId": "550e8400-e29b-41d4-a716-446655440011"
                }
                """;
        mockMvc.perform(post("/api/app/v1/boards/{boardId}/cards/{cardId}/move", boardId, cardId)
                        .header(HttpHeaders.AUTHORIZATION, authHeaderValue)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(boardId));
    }

    @Test
    void listar_tarjetas_por_etiqueta_deberia_responder_200() throws Exception {
        Board board = newBoardOwnedBy(currentUser.getId(), "Board Tags");
        String boardId = board.getId().value();
        String tagId = "550e8400-e29b-41d4-a716-446655440000";

        var card = new CardTask(CardId.generate(), BoardId.generate(), "Tarea", "Desc");
        when(boardService.getBoard(BoardId.of(boardId))).thenReturn(board);
        when(boardService.getCardsByTag(BoardId.of(boardId), tagId))
                .thenReturn(List.of(new TaggedCardResult("list-1", "To Do", card)));

        mockMvc.perform(get("/api/app/v1/boards/{boardId}/tags/{tagId}/cards", boardId, tagId)
                        .header(HttpHeaders.AUTHORIZATION, authHeaderValue))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].listId").value("list-1"))
                .andExpect(jsonPath("$[0].listTitle").value("To Do"))
                .andExpect(jsonPath("$[0].card.id").value(card.getId().value()));
    }

    @Test
    void eliminar_un_miembro_deberia_responder_200() throws Exception {
        Board board = newBoardOwnedBy(currentUser.getId(), "Board Members");
        String boardId = board.getId().value();
        String targetUserId = UserId.generate().value();

        when(boardService.getBoard(BoardId.of(boardId))).thenReturn(board);
        when(boardService.removeMember(any())).thenReturn(board);

        mockMvc.perform(delete("/api/app/v1/boards/{boardId}/members/{targetUserId}", boardId, targetUserId)
                        .header(HttpHeaders.AUTHORIZATION, authHeaderValue))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(boardId));
    }
    private Board newBoardOwnedBy(UserId ownerId, String name) {
        return new Board(
                BoardId.generate(),
                name,
                ownerId,
                new Email("owner@test.com"),
                "Done",
                "To Do",
                20L,
                50L
        );
    }
}

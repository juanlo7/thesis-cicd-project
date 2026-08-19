package es.umu.fium.pds.flowboard.adapters.rest;

import es.umu.fium.pds.flowboard.adapters.rest.dto.request.InviteByEmailRequest;
import es.umu.fium.pds.flowboard.adapters.rest.dto.request.JoinBoardRequest;
import es.umu.fium.pds.flowboard.adapters.rest.dto.response.history.HistoryEntryResponseDTO;
import es.umu.fium.pds.flowboard.adapters.rest.mappers.board.BoardCommandMapper;
import es.umu.fium.pds.flowboard.adapters.rest.mappers.board.BoardRestMapper;
import es.umu.fium.pds.flowboard.adapters.rest.mappers.board.TaggedCardRestMapper;
import es.umu.fium.pds.flowboard.adapters.rest.dto.request.board.*;
import es.umu.fium.pds.flowboard.adapters.rest.dto.response.board.BoardResponseDTO;
import es.umu.fium.pds.flowboard.adapters.rest.dto.response.board.TagResponseDTO;
import es.umu.fium.pds.flowboard.adapters.rest.dto.response.board.TaggedCardResponseDTO;
import es.umu.fium.pds.flowboard.adapters.rest.dto.response.history.HistoryPageResponseDTO;
import es.umu.fium.pds.flowboard.adapters.rest.dto.response.shared.ApiErrorResponseDTO;
import es.umu.fium.pds.flowboard.adapters.rest.mappers.history.HistoryRestMapper;
import es.umu.fium.pds.flowboard.domain.model.board.Board;
import es.umu.fium.pds.flowboard.domain.model.board.BoardId;
import es.umu.fium.pds.flowboard.domain.model.board.card.CardId;
import es.umu.fium.pds.flowboard.domain.model.history.GlobalHistoryEntry;
import es.umu.fium.pds.flowboard.domain.model.user.Email;
import es.umu.fium.pds.flowboard.domain.model.user.User;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;
import es.umu.fium.pds.flowboard.domain.ports.input.auth.JwtService;
import es.umu.fium.pds.flowboard.domain.ports.input.board.BoardService;
import es.umu.fium.pds.flowboard.domain.ports.input.board.TaggedCardResult;
import es.umu.fium.pds.flowboard.domain.ports.input.board.commands.*;
import es.umu.fium.pds.flowboard.domain.ports.input.history.HistoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/app/v1/boards")
@Validated
@io.swagger.v3.oas.annotations.tags.Tag(
        name = "Boards",
        description = "API REST para gestión de tableros, listas, tarjetas y etiquetas"
)
@SecurityRequirement(name = "bearerAuth")
public class BoardEndpoint {
    private final BoardService boardService;
    private final JwtService jwtService;
    private final es.umu.fium.pds.flowboard.domain.ports.output.persistence.UserRepository userRepository;
    private final BoardRestMapper boardRestMapper;
    private final BoardCommandMapper boardCommandMapper;
    private final TaggedCardRestMapper taggedCardRestMapper;
    private final HistoryService historyService;
    private final HistoryRestMapper historyRestMapper;

    public BoardEndpoint(
            BoardService boardService,
            JwtService jwtService,
            es.umu.fium.pds.flowboard.domain.ports.output.persistence.UserRepository userRepository,
            BoardRestMapper boardRestMapper,
            BoardCommandMapper boardCommandMapper,
            TaggedCardRestMapper taggedCardRestMapper,
            HistoryService historyService,
            HistoryRestMapper historyRestMapper
    ) {
        this.boardService = boardService;
        this.jwtService = jwtService;
        this.userRepository = userRepository;
        this.boardRestMapper = boardRestMapper;
        this.boardCommandMapper = boardCommandMapper;
        this.taggedCardRestMapper = taggedCardRestMapper;
        this.historyService = historyService;
        this.historyRestMapper = historyRestMapper;
    }

    @Operation(summary = "Listar tableros del usuario autenticado", description = "Devuelve los tableros donde el usuario autenticado es miembro")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Tableros recuperados",
                    content = @Content(array = @ArraySchema(schema = @Schema(implementation = BoardResponseDTO.class)))
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Token inválido o ausente",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Error interno del servidor",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            )
    })
    @GetMapping
    public ResponseEntity<List<BoardResponseDTO>> getMyBoards(
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader
    ) {
        User user = currentUser(authHeader);
        List<Board> boards = boardService.getBoardsByUser(user.getId());
        return ResponseEntity.ok(boards.stream().map(boardRestMapper::toResponse).toList());
    }

    @Operation(summary = "Obtener tablero por id", description = "Obtiene un tablero concreto si el usuario tiene permiso de lectura")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Tablero encontrado",
                    content = @Content(schema = @Schema(implementation = BoardResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Token inválido o ausente",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Sin permisos de lectura",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Tablero no encontrado",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Error interno del servidor",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            )
    })
    @GetMapping("/{boardId}")
    public ResponseEntity<BoardResponseDTO> getBoardById(
            @PathVariable String boardId,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader
    ) {
        User user = currentUser(authHeader);
        Board board = requireReadableBoard(BoardId.of(boardId), user.getId());
        return ResponseEntity.ok(boardRestMapper.toResponse(board));
    }

    @Operation(summary = "Crear tablero", description = "Crea un nuevo tablero para el usuario autenticado")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Tablero creado",
                    content = @Content(schema = @Schema(implementation = BoardResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Datos de entrada inválidos",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Token inválido o ausente",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Error interno del servidor",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            )
    })
    @PostMapping
    public ResponseEntity<BoardResponseDTO> createBoard(
            @RequestBody CreateBoardRequestDTO request,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader
    ) {
        User user = currentUser(authHeader);
        Board created = boardService.createBoard(boardCommandMapper.toCreateBoardCommand(request, user));
        return ResponseEntity.status(HttpStatus.CREATED).body(boardRestMapper.toResponse(created));
    }

    @Operation(summary = "Renombrar tablero", description = "Renombra un tablero existente")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Tablero renombrado",
                    content = @Content(schema = @Schema(implementation = BoardResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Datos de entrada inválidos",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Token inválido o ausente",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Sin permisos de escritura",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Tablero no encontrado",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Error interno del servidor",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            )
    })
    @PutMapping("/{boardId}")
    public ResponseEntity<BoardResponseDTO> renameBoard(
            @PathVariable String boardId,
            @RequestBody RenameBoardRequestDTO request,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader
    ) {
        User user = currentUser(authHeader);
        requireWritableBoard(BoardId.of(boardId), user.getId());
        Board updated = boardService.renameBoard(boardCommandMapper.toRenameBoardCommand(boardId, request, user.getId()));
        return ResponseEntity.ok(boardRestMapper.toResponse(updated));
    }

    @Operation(summary = "Eliminar tablero", description = "Elimina un tablero. Solo el owner puede hacerlo")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Tablero eliminado"),
            @ApiResponse(
                    responseCode = "401",
                    description = "Token inválido o ausente",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Solo owner puede eliminar",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Tablero no encontrado",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Error interno del servidor",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            )
    })
    @DeleteMapping("/{boardId}")
    public ResponseEntity<Void> deleteBoard(
            @PathVariable String boardId,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader
    ) {
        User user = currentUser(authHeader);
        Board board = boardService.getBoard(BoardId.of(boardId));
        if (!board.isOwner(user.getId())) {
            throw new SecurityException("Solo el owner puede eliminar el tablero");
        }
        boardService.deleteBoard(new DeleteBoardCommand(BoardId.of(boardId), user.getId()));
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Añadir lista", description = "Añade una lista al tablero")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Lista añadida",
                    content = @Content(schema = @Schema(implementation = BoardResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Datos de entrada inválidos o tablero bloqueado",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Token inválido o ausente",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Sin permisos de escritura",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Tablero no encontrado",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Error interno del servidor",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            )
    })
    @PostMapping("/{boardId}/lists")
    public ResponseEntity<BoardResponseDTO> addList(
            @PathVariable String boardId,
            @RequestBody AddListRequestDTO request,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader
    ) {
        User user = currentUser(authHeader);
        requireWritableBoard(BoardId.of(boardId), user.getId());
        Board updated = boardService.addList(boardCommandMapper.toAddListCommand(boardId, request, user.getId()));
        return ResponseEntity.status(HttpStatus.CREATED).body(boardRestMapper.toResponse(updated));
    }

    @Operation(summary = "Renombrar lista", description = "Renombra una lista existente del tablero")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Lista renombrada",
                    content = @Content(schema = @Schema(implementation = BoardResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Datos de entrada inválidos",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Token inválido o ausente",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Sin permisos de escritura",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Tablero o lista no encontrados",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Error interno del servidor",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            )
    })
    @PutMapping("/{boardId}/lists/{listId}")
    public ResponseEntity<BoardResponseDTO> renameList(
            @PathVariable String boardId,
            @PathVariable String listId,
            @RequestBody RenameListRequestDTO request,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader
    ) {
        User user = currentUser(authHeader);
        requireWritableBoard(BoardId.of(boardId), user.getId());
        Board updated = boardService.renameList(boardCommandMapper.toRenameListCommand(boardId, listId, request, user.getId()));
        return ResponseEntity.ok(boardRestMapper.toResponse(updated));
    }

    @Operation(summary = "Eliminar lista", description = "Elimina una lista del tablero")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Lista eliminada",
                    content = @Content(schema = @Schema(implementation = BoardResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Operación inválida (por ejemplo lista undroppable)",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Token inválido o ausente",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Sin permisos de escritura",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Tablero o lista no encontrados",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Error interno del servidor",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            )
    })
    @DeleteMapping("/{boardId}/lists/{listId}")
    public ResponseEntity<BoardResponseDTO> removeList(
            @PathVariable String boardId,
            @PathVariable String listId,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader
    ) {
        User user = currentUser(authHeader);
        requireWritableBoard(BoardId.of(boardId), user.getId());
        Board updated = boardService.removeList(boardCommandMapper.toRemoveListCommand(boardId, listId, user.getId()));
        return ResponseEntity.ok(boardRestMapper.toResponse(updated));
    }

    @Operation(summary = "Crear tarjeta tipo TASK", description = "Crea una CardTask en una lista y opcionalmente añade subtareas y tags")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Tarjeta TASK creada",
                    content = @Content(schema = @Schema(implementation = BoardResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Datos inválidos o estado inválido del tablero",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Token inválido o ausente",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Sin permisos de escritura",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Tablero, lista o tag no encontrados",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Error interno del servidor",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            )
    })
    @PostMapping("/{boardId}/lists/{listId}/cards/task")
    public ResponseEntity<BoardResponseDTO> createTaskCard(
            @PathVariable String boardId,
            @PathVariable String listId,
            @RequestBody CreateTaskCardRequestDTO request,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader
    ) {
        User user = currentUser(authHeader);
        requireWritableBoard(BoardId.of(boardId), user.getId());
        AddCardCommand addCardCommand = boardCommandMapper.toAddTaskCardCommand(boardId, listId, request, user.getId());
        Board updated = boardService.addCard(addCardCommand);
        CardId cardId = addCardCommand.card().getId();
        List<AddSubTaskCommand> subTaskCommands = boardCommandMapper.toAddSubTaskCommands(boardId, cardId, request.subTasks(), user.getId());
        for (AddSubTaskCommand cmd : subTaskCommands) {
            updated = boardService.addSubTask(cmd);
        }
        List<AddTagToCardCommand> tagCommands = boardCommandMapper.toAddTagToCardCommands(boardId, cardId, request.tagIds(), user.getId());
        for (AddTagToCardCommand cmd : tagCommands) {
            updated = boardService.addTagToCard(cmd);
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(boardRestMapper.toResponse(updated));
    }

    @Operation(summary = "Crear tarjeta tipo CHECKLIST", description = "Crea una CardChecklist en una lista y opcionalmente añade items y tags")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Tarjeta CHECKLIST creada",
                    content = @Content(schema = @Schema(implementation = BoardResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Datos inválidos o estado inválido del tablero",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Token inválido o ausente",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Sin permisos de escritura",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Tablero, lista o tag no encontrados",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Error interno del servidor",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            )
    })
    @PostMapping("/{boardId}/lists/{listId}/cards/checklist")
    public ResponseEntity<BoardResponseDTO> createChecklistCard(
            @PathVariable String boardId,
            @PathVariable String listId,
            @RequestBody CreateChecklistCardRequestDTO request,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader
    ) {
        User user = currentUser(authHeader);
        requireWritableBoard(BoardId.of(boardId), user.getId());
        AddCardCommand addCardCommand = boardCommandMapper.toAddChecklistCardCommand(boardId, listId, request, user.getId());
        Board updated = boardService.addCard(addCardCommand);
        CardId cardId = addCardCommand.card().getId();
        List<AddCheckItemCommand> checkItemCommands = boardCommandMapper.toAddCheckItemCommands(boardId, cardId, request.checkItems(), user.getId());
        for (AddCheckItemCommand cmd : checkItemCommands) {
            updated = boardService.addCheckItem(cmd);
        }
        List<AddTagToCardCommand> tagCommands = boardCommandMapper.toAddTagToCardCommands(boardId, cardId, request.tagIds(), user.getId());
        for (AddTagToCardCommand cmd : tagCommands) {
            updated = boardService.addTagToCard(cmd);
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(boardRestMapper.toResponse(updated));
    }

    @Operation(summary = "Actualizar tarjeta", description = "Actualiza nombre y descripción de una tarjeta")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Tarjeta actualizada",
                    content = @Content(schema = @Schema(implementation = BoardResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Datos inválidos",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Token inválido o ausente",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Sin permisos de escritura",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Tablero o tarjeta no encontrados",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Error interno del servidor",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            )
    })
    @PutMapping("/{boardId}/cards/{cardId}")
    public ResponseEntity<BoardResponseDTO> updateCard(
            @PathVariable String boardId,
            @PathVariable String cardId,
            @RequestBody UpdateCardRequestDTO request,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader
    ) {
        User user = currentUser(authHeader);
        requireWritableBoard(BoardId.of(boardId), user.getId());
        Board updated = boardService.renameCard(boardCommandMapper.toRenameCardCommand(boardId, cardId, request, user.getId()));
        updated = boardService.changeCardDescription(boardCommandMapper.toChangeCardDescriptionCommand(boardId, cardId, request, user.getId()));
        return ResponseEntity.ok(boardRestMapper.toResponse(updated));
    }

    @Operation(summary = "Eliminar tarjeta", description = "Elimina una tarjeta de una lista")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Tarjeta eliminada",
                    content = @Content(schema = @Schema(implementation = BoardResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Datos inválidos",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Token inválido o ausente",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Sin permisos de escritura",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Tablero, lista o tarjeta no encontrados",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Error interno del servidor",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            )
    })
    @DeleteMapping("/{boardId}/lists/{listId}/cards/{cardId}")
    public ResponseEntity<BoardResponseDTO> deleteCard(
            @PathVariable String boardId,
            @PathVariable String listId,
            @PathVariable String cardId,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader
    ) {
        User user = currentUser(authHeader);
        requireWritableBoard(BoardId.of(boardId), user.getId());
        Board updated = boardService.removeCard(boardCommandMapper.toRemoveCardCommand(boardId, listId, cardId, user.getId()));
        return ResponseEntity.ok(boardRestMapper.toResponse(updated));
    }

    @Operation(summary = "Mover tarjeta", description = "Mueve una tarjeta entre listas del mismo tablero")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Tarjeta movida",
                    content = @Content(schema = @Schema(implementation = BoardResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Datos inválidos o operación no válida",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Token inválido o ausente",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Sin permisos de escritura",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Tablero, tarjeta o lista no encontrados",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Error interno del servidor",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            )
    })
    @PostMapping("/{boardId}/cards/{cardId}/move")
    public ResponseEntity<BoardResponseDTO> moveCard(
            @PathVariable String boardId,
            @PathVariable String cardId,
            @RequestBody MoveCardRequestDTO request,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader
    ) {
        User user = currentUser(authHeader);
        requireWritableBoard(BoardId.of(boardId), user.getId());
        Board updated = boardService.moveCard(boardCommandMapper.toMoveCardCommand(boardId, cardId, request, user.getId()));
        return ResponseEntity.ok(boardRestMapper.toResponse(updated));
    }

    @Operation(summary = "Completar tarjeta", description = "Marca tarjeta como completada moviéndola a la lista de completadas")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Tarjeta completada",
                    content = @Content(schema = @Schema(implementation = BoardResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Datos inválidos u operación no válida",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Token inválido o ausente",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Sin permisos de escritura",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Tablero, tarjeta o lista no encontrados",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Error interno del servidor",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            )
    })
    @PostMapping("/{boardId}/cards/{cardId}/complete")
    public ResponseEntity<BoardResponseDTO> completeCard(
            @PathVariable String boardId,
            @PathVariable String cardId,
            @RequestBody CompleteCardRequestDTO request,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader
    ) {
        User user = currentUser(authHeader);
        requireWritableBoard(BoardId.of(boardId), user.getId());
        Board updated = boardService.completeCard(boardCommandMapper.toCompleteCardCommand(boardId, cardId, request, user.getId()));
        return ResponseEntity.ok(boardRestMapper.toResponse(updated));
    }

    @Operation(summary = "Añadir tag al tablero", description = "Crea un nuevo tag en el tablero")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Tag creado",
                    content = @Content(schema = @Schema(implementation = BoardResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Datos inválidos o tag duplicado",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Token inválido o ausente",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Sin permisos de escritura",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Tablero no encontrado",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Error interno del servidor",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            )
    })
    @PostMapping("/{boardId}/tags")
    public ResponseEntity<BoardResponseDTO> addTag(
            @PathVariable String boardId,
            @RequestBody AddTagRequestDTO request,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader
    ) {
        User user = currentUser(authHeader);
        requireWritableBoard(BoardId.of(boardId), user.getId());
        Board updated = boardService.addTag(boardCommandMapper.toAddTagCommand(boardId, request, user.getId()));
        return ResponseEntity.status(HttpStatus.CREATED).body(boardRestMapper.toResponse(updated));
    }

    @Operation(summary = "Listar tags del tablero", description = "Devuelve todos los tags definidos en el tablero")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Tags recuperados",
                    content = @Content(array = @ArraySchema(schema = @Schema(implementation = TagResponseDTO.class)))
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Token inválido o ausente",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Sin permisos de lectura",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Tablero no encontrado",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Error interno del servidor",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            )
    })
    @GetMapping("/{boardId}/tags")
    public ResponseEntity<List<TagResponseDTO>> getTags(
            @PathVariable String boardId,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader
    ) {
        User user = currentUser(authHeader);
        Board board = requireReadableBoard(BoardId.of(boardId), user.getId());
        return ResponseEntity.ok(boardRestMapper.toTagResponseList(board));
    }

    @Operation(summary = "Obtener cards por tag", description = "Devuelve las tarjetas de un tablero asociadas a un tag")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Cards filtradas por tag",
                    content = @Content(array = @ArraySchema(schema = @Schema(implementation = TaggedCardResponseDTO.class)))
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Token inválido o ausente",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Sin permisos de lectura",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Tablero o tag no encontrados",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Error interno del servidor",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            )
    })
    @GetMapping("/{boardId}/tags/{tagId}/cards")
    public ResponseEntity<List<TaggedCardResponseDTO>> getCardsByTag(
            @PathVariable String boardId,
            @PathVariable String tagId,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader
    ) {
        User user = currentUser(authHeader);
        Board board = requireReadableBoard(BoardId.of(boardId), user.getId());
        List<TaggedCardResult> filtered = boardService.getCardsByTag(board.getId(), tagId);
        return ResponseEntity.ok(taggedCardRestMapper.toResponseList(filtered));
    }

    @Operation(summary = "Eliminar tag del tablero", description = "Elimina un tag y su asociación con las tarjetas")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Tag eliminado",
                    content = @Content(schema = @Schema(implementation = BoardResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Operación inválida",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Token inválido o ausente",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Sin permisos de escritura",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Tablero o tag no encontrados",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Error interno del servidor",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            )
    })
    @DeleteMapping("/{boardId}/tags/{tagId}")
    public ResponseEntity<BoardResponseDTO> removeTag(
            @PathVariable String boardId,
            @PathVariable String tagId,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader
    ) {
        User user = currentUser(authHeader);
        requireWritableBoard(BoardId.of(boardId), user.getId());
        Board updated = boardService.removeTag(boardCommandMapper.toRemoveTagCommand(boardId, tagId, user.getId()));
        return ResponseEntity.ok(boardRestMapper.toResponse(updated));
    }

    @Operation(summary = "Renombrar tag", description = "Cambia el nombre de un tag")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Tag renombrado",
                    content = @Content(schema = @Schema(implementation = BoardResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Datos inválidos o nombre duplicado",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Token inválido o ausente",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Sin permisos de escritura",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Tablero o tag no encontrados",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Error interno del servidor",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            )
    })
    @PutMapping("/{boardId}/tags/{tagId}/name")
    public ResponseEntity<BoardResponseDTO> renameTag(
            @PathVariable String boardId,
            @PathVariable String tagId,
            @RequestBody RenameTagRequestDTO request,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader
    ) {
        User user = currentUser(authHeader);
        requireWritableBoard(BoardId.of(boardId), user.getId());
        Board updated = boardService.renameTag(boardCommandMapper.toRenameTagCommand(boardId, tagId, request, user.getId()));
        return ResponseEntity.ok(boardRestMapper.toResponse(updated));
    }

    @Operation(summary = "Recolorear tag", description = "Cambia el color de un tag")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Tag recoloreado",
                    content = @Content(schema = @Schema(implementation = BoardResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Color inválido",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Token inválido o ausente",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Sin permisos de escritura",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Tablero o tag no encontrados",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Error interno del servidor",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            )
    })
    @PutMapping("/{boardId}/tags/{tagId}/color")
    public ResponseEntity<BoardResponseDTO> recolorTag(
            @PathVariable String boardId,
            @PathVariable String tagId,
            @RequestBody RecolorTagRequestDTO request,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader
    ) {
        User user = currentUser(authHeader);
        requireWritableBoard(BoardId.of(boardId), user.getId());
        Board updated = boardService.recolorTag(boardCommandMapper.toRecolorTagCommand(boardId, tagId, request, user.getId()));
        return ResponseEntity.ok(boardRestMapper.toResponse(updated));
    }

    @Operation(summary = "Asignar tag a tarjeta", description = "Asigna un tag existente del tablero a una tarjeta")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Tag asignado a tarjeta",
                    content = @Content(schema = @Schema(implementation = BoardResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Operación inválida",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Token inválido o ausente",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Sin permisos de escritura",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Tablero, tarjeta o tag no encontrados",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Error interno del servidor",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            )
    })
    @PostMapping("/{boardId}/cards/{cardId}/tags/{tagId}")
    public ResponseEntity<BoardResponseDTO> addTagToCard(
            @PathVariable String boardId,
            @PathVariable String cardId,
            @PathVariable String tagId,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader
    ) {
        User user = currentUser(authHeader);
        requireWritableBoard(BoardId.of(boardId), user.getId());
        Board updated = boardService.addTagToCard(boardCommandMapper.toAddTagToCardCommand(boardId, cardId, tagId, user.getId()));
        return ResponseEntity.ok(boardRestMapper.toResponse(updated));
    }

    @Operation(summary = "Desasignar tag de tarjeta", description = "Elimina la asociación entre tag y tarjeta")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Tag desasignado de tarjeta",
                    content = @Content(schema = @Schema(implementation = BoardResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Operación inválida",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Token inválido o ausente",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Sin permisos de escritura",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Tablero, tarjeta o tag no encontrados",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Error interno del servidor",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            )
    })
    @DeleteMapping("/{boardId}/cards/{cardId}/tags/{tagId}")
    public ResponseEntity<BoardResponseDTO> removeTagFromCard(
            @PathVariable String boardId,
            @PathVariable String cardId,
            @PathVariable String tagId,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader
    ) {
        User user = currentUser(authHeader);
        requireWritableBoard(BoardId.of(boardId), user.getId());
        Board updated = boardService.removeTagFromCard(boardCommandMapper.toRemoveTagFromCardCommand(boardId, cardId, tagId, user.getId()));
        return ResponseEntity.ok(boardRestMapper.toResponse(updated));
    }

    @Operation(summary = "Mover lista", description = "Reordena una lista dentro del tablero")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Lista movida",
                    content = @Content(schema = @Schema(implementation = BoardResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Datos inválidos o posición fuera de rango",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Token inválido o ausente",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Sin permisos de escritura",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Tablero o lista no encontrados",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Error interno del servidor",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            )
    })
    @PostMapping("/{boardId}/lists/{listId}/move")
    public ResponseEntity<BoardResponseDTO> moveList(
            @PathVariable String boardId,
            @PathVariable String listId,
            @RequestBody MoveListRequestDTO request,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader
    ) {
        User user = currentUser(authHeader);
        requireWritableBoard(BoardId.of(boardId), user.getId());
        Board updated = boardService.moveList(boardCommandMapper.toMoveListCommand(boardId, listId, request, user.getId()));
        return ResponseEntity.ok(boardRestMapper.toResponse(updated));
    }

    @Operation(summary = "Añadir subtarea", description = "Añade una subtarea a una tarjeta TASK")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Subtarea añadida",
                    content = @Content(schema = @Schema(implementation = BoardResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Datos inválidos o tarjeta no es de tipo TASK",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Token inválido o ausente",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Sin permisos de escritura",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Tablero o tarjeta no encontrados",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Error interno del servidor",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            )
    })
    @PostMapping("/{boardId}/cards/{cardId}/subtasks")
    public ResponseEntity<BoardResponseDTO> addSubTask(
            @PathVariable String boardId,
            @PathVariable String cardId,
            @RequestBody AddSubTaskRequestDTO request,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader
    ) {
        User user = currentUser(authHeader);
        requireWritableBoard(BoardId.of(boardId), user.getId());
        Board updated = boardService.addSubTask(boardCommandMapper.toAddSubTaskCommand(boardId, cardId, request, user.getId()));
        return ResponseEntity.ok(boardRestMapper.toResponse(updated));
    }

    @Operation(summary = "Eliminar subtarea", description = "Elimina una subtarea de una tarjeta TASK")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Subtarea eliminada",
                    content = @Content(schema = @Schema(implementation = BoardResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Operación inválida",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Token inválido o ausente",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Sin permisos de escritura",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Tablero, tarjeta o subtarea no encontrados",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Error interno del servidor",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            )
    })
    @DeleteMapping("/{boardId}/cards/{cardId}/subtasks/{subTaskId}")
    public ResponseEntity<BoardResponseDTO> removeSubTask(
            @PathVariable String boardId,
            @PathVariable String cardId,
            @PathVariable String subTaskId,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader
    ) {
        User user = currentUser(authHeader);
        requireWritableBoard(BoardId.of(boardId), user.getId());
        Board updated = boardService.removeSubTask(boardCommandMapper.toRemoveSubTaskCommand(boardId, cardId, subTaskId, user.getId()));
        return ResponseEntity.ok(boardRestMapper.toResponse(updated));
    }

    @Operation(summary = "Actualizar subtarea", description = "Actualiza nombre y descripción de una subtarea TASK")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Subtarea actualizada", content = @Content(schema = @Schema(implementation = BoardResponseDTO.class))),
            @ApiResponse(responseCode = "400", description = "Datos inválidos u operación inválida", content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))),
            @ApiResponse(responseCode = "401", description = "Token inválido o ausente", content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))),
            @ApiResponse(responseCode = "403", description = "Sin permisos de escritura", content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))),
            @ApiResponse(responseCode = "404", description = "Tablero, tarjeta o subtarea no encontrados", content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))),
            @ApiResponse(responseCode = "500", description = "Error interno del servidor", content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class)))
    })
    @PutMapping("/{boardId}/cards/{cardId}/subtasks/{subTaskId}")
    public ResponseEntity<BoardResponseDTO> updateSubTask(
            @PathVariable String boardId,
            @PathVariable String cardId,
            @PathVariable String subTaskId,
            @RequestBody UpdateSubTaskRequestDTO request,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader
    ) {
        User user = currentUser(authHeader);
        requireWritableBoard(BoardId.of(boardId), user.getId());
        Board updated = boardService.updateSubTask(
                boardCommandMapper.toUpdateSubTaskCommand(boardId, cardId, subTaskId, request, user.getId())
        );
        return ResponseEntity.ok(boardRestMapper.toResponse(updated));
    }

    @Operation(summary = "Completar subtarea", description = "Marca una subtarea como completada")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Subtarea completada",
                    content = @Content(schema = @Schema(implementation = BoardResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Subtarea ya completada u operación inválida",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Token inválido o ausente",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Sin permisos de escritura",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Tablero, tarjeta o subtarea no encontrados",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Error interno del servidor",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            )
    })
    @PostMapping("/{boardId}/cards/{cardId}/subtasks/{subTaskId}/complete")
    public ResponseEntity<BoardResponseDTO> completeSubTask(
            @PathVariable String boardId,
            @PathVariable String cardId,
            @PathVariable String subTaskId,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader
    ) {
        User user = currentUser(authHeader);
        requireWritableBoard(BoardId.of(boardId), user.getId());
        Board updated = boardService.completeSubTask(boardCommandMapper.toCompleteSubTaskCommand(boardId, cardId, subTaskId, user.getId()));
        return ResponseEntity.ok(boardRestMapper.toResponse(updated));
    }

    @Operation(summary = "Descompletar subtarea", description = "Marca una subtarea como no completada")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Subtarea desmarcada",
                    content = @Content(schema = @Schema(implementation = BoardResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Subtarea ya no completada u operación inválida",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Token inválido o ausente",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Sin permisos de escritura",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Tablero, tarjeta o subtarea no encontrados",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Error interno del servidor",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            )
    })
    @PostMapping("/{boardId}/cards/{cardId}/subtasks/{subTaskId}/uncomplete")
    public ResponseEntity<BoardResponseDTO> uncompleteSubTask(
            @PathVariable String boardId,
            @PathVariable String cardId,
            @PathVariable String subTaskId,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader
    ) {
        User user = currentUser(authHeader);
        requireWritableBoard(BoardId.of(boardId), user.getId());
        Board updated = boardService.uncompleteSubTask(boardCommandMapper.toUncompleteSubTaskCommand(boardId, cardId, subTaskId, user.getId()));
        return ResponseEntity.ok(boardRestMapper.toResponse(updated));
    }

    @Operation(summary = "Añadir check item", description = "Añade un item a una tarjeta CHECKLIST")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Check item añadido",
                    content = @Content(schema = @Schema(implementation = BoardResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Datos inválidos o tarjeta no es de tipo CHECKLIST",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Token inválido o ausente",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Sin permisos de escritura",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Tablero o tarjeta no encontrados",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Error interno del servidor",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            )
    })
    @PostMapping("/{boardId}/cards/{cardId}/check-items")
    public ResponseEntity<BoardResponseDTO> addCheckItem(
            @PathVariable String boardId,
            @PathVariable String cardId,
            @RequestBody AddCheckItemRequestDTO request,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader
    ) {
        User user = currentUser(authHeader);
        requireWritableBoard(BoardId.of(boardId), user.getId());
        Board updated = boardService.addCheckItem(boardCommandMapper.toAddCheckItemCommand(boardId, cardId, request, user.getId()));
        return ResponseEntity.ok(boardRestMapper.toResponse(updated));
    }

    @Operation(summary = "Eliminar check item", description = "Elimina un item de una tarjeta CHECKLIST")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Check item eliminado",
                    content = @Content(schema = @Schema(implementation = BoardResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Operación inválida",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Token inválido o ausente",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Sin permisos de escritura",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Tablero, tarjeta o check item no encontrados",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Error interno del servidor",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            )
    })
    @DeleteMapping("/{boardId}/cards/{cardId}/check-items/{checkItemId}")
    public ResponseEntity<BoardResponseDTO> removeCheckItem(
            @PathVariable String boardId,
            @PathVariable String cardId,
            @PathVariable String checkItemId,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader
    ) {
        User user = currentUser(authHeader);
        requireWritableBoard(BoardId.of(boardId), user.getId());
        Board updated = boardService.removeCheckItem(boardCommandMapper.toRemoveCheckItemCommand(boardId, cardId, checkItemId, user.getId()));
        return ResponseEntity.ok(boardRestMapper.toResponse(updated));
    }

    @Operation(summary = "Marcar check item", description = "Marca un check item como completado")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Check item marcado",
                    content = @Content(schema = @Schema(implementation = BoardResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Check item ya marcado u operación inválida",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Token inválido o ausente",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Sin permisos de escritura",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Tablero, tarjeta o check item no encontrados",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Error interno del servidor",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            )
    })
    @PostMapping("/{boardId}/cards/{cardId}/check-items/{checkItemId}/check")
    public ResponseEntity<BoardResponseDTO> checkItem(
            @PathVariable String boardId,
            @PathVariable String cardId,
            @PathVariable String checkItemId,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader
    ) {
        User user = currentUser(authHeader);
        requireWritableBoard(BoardId.of(boardId), user.getId());
        Board updated = boardService.checkItem(boardCommandMapper.toCheckItemCommand(boardId, cardId, checkItemId, user.getId()));
        return ResponseEntity.ok(boardRestMapper.toResponse(updated));
    }

    @Operation(summary = "Desmarcar check item", description = "Marca un check item como no completado")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Check item desmarcado",
                    content = @Content(schema = @Schema(implementation = BoardResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Check item ya desmarcado u operación inválida",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Token inválido o ausente",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Sin permisos de escritura",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Tablero, tarjeta o check item no encontrados",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Error interno del servidor",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            )
    })
    @PostMapping("/{boardId}/cards/{cardId}/check-items/{checkItemId}/uncheck")
    public ResponseEntity<BoardResponseDTO> uncheckItem(
            @PathVariable String boardId,
            @PathVariable String cardId,
            @PathVariable String checkItemId,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader
    ) {
        User user = currentUser(authHeader);
        requireWritableBoard(BoardId.of(boardId), user.getId());
        Board updated = boardService.uncheckItem(boardCommandMapper.toUncheckItemCommand(boardId, cardId, checkItemId, user.getId()));
        return ResponseEntity.ok(boardRestMapper.toResponse(updated));
    }

    private User currentUser(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            throw new IllegalArgumentException("Authorization header inválida");
        }
        String token = authHeader.substring(7);
        String email = jwtService.extractEmail(token);
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Token sin subject/email");
        }
        return userRepository.findByEmail(email);
    }

    @Operation(summary = "Bloquear tablero", description = "Bloquea el tablero para impedir crear nuevas tarjetas")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Tablero bloqueado",
                    content = @Content(schema = @Schema(implementation = BoardResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Tablero ya bloqueado u operación inválida",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Token inválido o ausente",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Sin permisos de escritura",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Tablero no encontrado",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Error interno del servidor",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            )
    })
    @PostMapping("/{boardId}/lock")
    public ResponseEntity<BoardResponseDTO> lockBoard(
            @PathVariable String boardId,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader
    ) {
        User user = currentUser(authHeader);
        requireWritableBoard(BoardId.of(boardId), user.getId());
        Board updated = boardService.lockBoard(boardCommandMapper.toLockBoardCommand(boardId, user.getId()));
        return ResponseEntity.ok(boardRestMapper.toResponse(updated));
    }

    @Operation(summary = "Desbloquear tablero", description = "Desbloquea el tablero para permitir crear nuevas tarjetas")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Tablero desbloqueado",
                    content = @Content(schema = @Schema(implementation = BoardResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Tablero ya desbloqueado u operación inválida",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Token inválido o ausente",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Sin permisos de escritura",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Tablero no encontrado",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Error interno del servidor",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            )
    })
    @PostMapping("/{boardId}/unlock")
    public ResponseEntity<BoardResponseDTO> unlockBoard(
            @PathVariable String boardId,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader
    ) {
        User user = currentUser(authHeader);
        requireWritableBoard(BoardId.of(boardId), user.getId());
        Board updated = boardService.unlockBoard(boardCommandMapper.toUnlockBoardCommand(boardId, user.getId()));
        return ResponseEntity.ok(boardRestMapper.toResponse(updated));
    }

    @Operation(summary = "Obtener historial del tablero", description = "Devuelve el historial de acciones del tablero ordenado por fecha descendente")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Historial recuperado",
                    content = @Content(schema = @Schema(implementation = HistoryPageResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Token inválido o ausente",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Sin permisos de lectura",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Tablero no encontrado",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Error interno del servidor",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponseDTO.class))
            )
    })
    @GetMapping("/{boardId}/history")
    public ResponseEntity<HistoryPageResponseDTO> getBoardHistory(
            @PathVariable String boardId,
            @PageableDefault(size = 25, sort = "occurredAt", direction = Sort.Direction.DESC) Pageable pageable,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader
    ) {
        User user = currentUser(authHeader);
        Board board = requireReadableBoard(BoardId.of(boardId), user.getId());
        Page<GlobalHistoryEntry> historyPage = historyService.getBoardHistory(board.getId(), pageable);
        return ResponseEntity.ok(historyRestMapper.toPageResponse(historyPage));
    }

    @Operation(summary = "Unirse a un tablero por código", description = "Permite a un usuario unirse a un tablero conociendo su UUID.")
    @PostMapping("/join")
    public ResponseEntity<BoardResponseDTO> joinBoard(
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader,
            @RequestBody JoinBoardRequest request
    ) {
        User user = currentUser(authHeader);
        JoinBoardCommand cmd = new JoinBoardCommand(BoardId.of(request.code()), user.getId(), user.getEmail());
        Board board = boardService.joinBoard(cmd);
        return ResponseEntity.ok(boardRestMapper.toResponse(board));
    }

    @Operation(summary = "Invitar usuario a un tablero", description = "Envía un correo de invitación a un usuario para unirse al tablero.")
    @PostMapping("/{boardId}/members/invite")
    public ResponseEntity<Void> inviteByEmail(
            @PathVariable String boardId,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader,
            @RequestBody InviteByEmailRequest request
    ) {
        User user = currentUser(authHeader);
        requireOwnerBoard(BoardId.of(boardId), user.getId());
        InviteByEmailCommand cmd = new InviteByEmailCommand(BoardId.of(boardId), new Email(request.email()), user.getId(), user.getName());
        boardService.inviteByEmail(cmd);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{boardId}/members/{targetUserId}")
    public ResponseEntity<BoardResponseDTO> removeMember(
            @PathVariable String boardId,
            @PathVariable String targetUserId,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader
    ) {
        User user = currentUser(authHeader);
        requireOwnerBoard(BoardId.of(boardId), user.getId());
        RemoveMemberCommand cmd = new RemoveMemberCommand(
                BoardId.of(boardId),
                UserId.of(targetUserId),
                user.getEmail(),
                user.getId()
        );
        Board board = boardService.removeMember(cmd);
        return ResponseEntity.ok(boardRestMapper.toResponse(board));
    }

    @PutMapping("/{boardId}/members/{targetUserId}/role")
    public ResponseEntity<BoardResponseDTO> changeMemberRole(
            @PathVariable String boardId,
            @PathVariable String targetUserId,
            @RequestBody ChangeRoleRequest request,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader
    ) {
        User user = currentUser(authHeader);
        requireOwnerBoard(BoardId.of(boardId), user.getId());
        ChangeMemberRoleCommand cmd = new ChangeMemberRoleCommand(
                BoardId.of(boardId),
                UserId.of(targetUserId),
                es.umu.fium.pds.flowboard.domain.model.user.BoardRole.valueOf(request.role()),
                user.getEmail(),
                user.getId()
        );
        Board board = boardService.changeMemberRole(cmd);
        return ResponseEntity.ok(boardRestMapper.toResponse(board));
    }

    private Board requireOwnerBoard(BoardId boardId, UserId userId) {
        Board board = boardService.getBoard(boardId);
        if (!board.isOwner(userId)) {
            throw new SecurityException("Solo el dueño del tablero puede realizar esta acción");
        }
        return board;
    }

    private Board requireReadableBoard(BoardId boardId, UserId userId) {
        Board board = boardService.getBoard(boardId);
        if (!board.canRead(userId)) {
            throw new SecurityException("No tienes permisos de lectura en este tablero");
        }
        return board;
    }

    private Board requireWritableBoard(BoardId boardId, UserId userId) {
        Board board = boardService.getBoard(boardId);
        if (!board.canWrite(userId)) {
            throw new SecurityException("No tienes permisos de escritura en este tablero");
        }
        return board;
    }
}

package es.umu.fium.pds.flowboard;

import es.umu.fium.pds.flowboard.domain.exceptions.BoardNotFoundException;
import es.umu.fium.pds.flowboard.domain.model.board.Board;
import es.umu.fium.pds.flowboard.domain.model.board.BoardId;
import es.umu.fium.pds.flowboard.domain.model.user.Email;
import es.umu.fium.pds.flowboard.domain.model.user.User;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;
import es.umu.fium.pds.flowboard.domain.ports.input.board.BoardService;
import es.umu.fium.pds.flowboard.domain.ports.input.board.commands.CreateBoardCommand;
import es.umu.fium.pds.flowboard.domain.ports.input.board.commands.DeleteBoardCommand;
import es.umu.fium.pds.flowboard.domain.ports.output.persistence.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DeleteBoardIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private BoardService boardService;

    @Autowired
    private UserRepository userRepository;

    @Test
    void deleteBoardRemovesItFromTheOwnersBoards() {
        UserId userId = UserId.generate();
        // El correo lleva el identificador para no chocar con el de otras pruebas: la tabla
        // `users` tiene ahora una restriccion de unicidad sobre esta columna.
        String email = "delete-" + userId.value() + "@test.com";
        userRepository.save(User.reconstitute(userId.value(), "Test User", email, "hash", true));

        Board board = boardService.createBoard(new CreateBoardCommand(
                "Test Board", userId, new Email(email), "Finished", "Default", 10L, 10L));
        BoardId boardId = board.getId();

        assertTrue(boardService.getBoardsByUser(userId).stream()
                        .anyMatch(b -> b.getId().equals(boardId)),
                "el tablero recien creado deberia aparecer entre los del usuario");

        boardService.deleteBoard(new DeleteBoardCommand(boardId, userId));

        // El borrado arrastra en cascada listas, tarjetas, etiquetas y pertenencias.
        assertThrows(BoardNotFoundException.class, () -> boardService.getBoard(boardId),
                "el tablero ya no deberia poder recuperarse");
        assertEquals(0, boardService.getBoardsByUser(userId).size(),
                "el usuario no deberia conservar ninguna pertenencia al tablero borrado");
    }
}

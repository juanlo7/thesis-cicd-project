package es.umu.fium.pds.flowboard;

import es.umu.fium.pds.flowboard.domain.model.board.Board;
import es.umu.fium.pds.flowboard.domain.model.user.User;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;
import es.umu.fium.pds.flowboard.domain.model.user.Email;
import es.umu.fium.pds.flowboard.domain.ports.input.board.BoardService;
import es.umu.fium.pds.flowboard.domain.ports.input.board.commands.CreateBoardCommand;
import es.umu.fium.pds.flowboard.domain.ports.input.board.commands.DeleteBoardCommand;
import es.umu.fium.pds.flowboard.domain.ports.output.persistence.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import es.umu.fium.pds.flowboard.domain.ports.input.board.commands.AddListCommand;
import es.umu.fium.pds.flowboard.domain.ports.input.board.commands.AddTagCommand;

@ActiveProfiles("test")
@SpringBootTest
public class DeleteBoardIntegrationTest {

    @Autowired
    private BoardService boardService;

    @Autowired
    private UserRepository userRepository;

    @Test
    public void testDeleteBoard() {
        
        UserId userId = UserId.generate();
        User user = User.reconstitute(userId.value(), "Test User", "test@test.com", "hash", true);
        userRepository.save(user);

        
        CreateBoardCommand createCmd = new CreateBoardCommand(
            "Test Board",
            userId,
            new Email("test@test.com"),
            "Finished",
            "Default",
            10L,
            10L
        );
        Board board = boardService.createBoard(createCmd);
        

        DeleteBoardCommand delCmd = new DeleteBoardCommand(board.getId(), userId);
        
        try {
            boardService.deleteBoard(delCmd);
            
        } catch (Exception e) {
            
            
            throw e;
        }
    }
}
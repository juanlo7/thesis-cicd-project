package es.umu.fium.pds.flowboard;

import es.umu.fium.pds.flowboard.domain.model.board.Board;
import es.umu.fium.pds.flowboard.domain.model.user.BoardRole;
import es.umu.fium.pds.flowboard.domain.model.user.User;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;
import es.umu.fium.pds.flowboard.domain.model.user.Email;
import es.umu.fium.pds.flowboard.domain.ports.input.board.BoardService;
import es.umu.fium.pds.flowboard.domain.ports.input.board.commands.CreateBoardCommand;
import es.umu.fium.pds.flowboard.domain.ports.input.board.commands.RemoveMemberCommand;
import es.umu.fium.pds.flowboard.domain.ports.output.persistence.BoardRepository;
import es.umu.fium.pds.flowboard.domain.ports.output.persistence.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

public class RemoveMemberIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private BoardService boardService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BoardRepository boardRepository;

    @Test
    public void testRemoveMember() {
        
        UserId ownerId = UserId.generate();
        // Correos unicos por ejecucion: `users.email` tiene ahora restriccion de unicidad.
        String ownerEmail = "owner-" + ownerId.value() + "@test.com";
        User owner = User.reconstitute(ownerId.value(), "Owner User", ownerEmail, "hash", true);
        userRepository.save(owner);

        UserId memberId = UserId.generate();
        String memberEmail = "member-" + memberId.value() + "@test.com";
        User member = User.reconstitute(memberId.value(), "Member User", memberEmail, "hash", true);
        userRepository.save(member);
        
        CreateBoardCommand createCmd = new CreateBoardCommand(
            "Test Board",
            ownerId,
            new Email(ownerEmail),
            "Finished",
            "Default",
            10L,
            10L
        );
        Board board = boardService.createBoard(createCmd);
        

        // Add member directly and save to avoid email sending
        board.addMember(memberId, BoardRole.READER, new Email(memberEmail), ownerId);
        boardRepository.save(board);
        

        board = boardService.getBoard(board.getId());
        assertEquals(2, board.getMembers().size());

        RemoveMemberCommand removeCmd = new RemoveMemberCommand(board.getId(), memberId, new Email(ownerEmail), ownerId);
        board = boardService.removeMember(removeCmd);
        
        

        board = boardService.getBoard(board.getId());
        assertEquals(1, board.getMembers().size());
        assertFalse(board.getMembers().stream().anyMatch(m -> m.userId().equals(memberId)));
    }
}
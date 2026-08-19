package es.umu.fium.pds.flowboard.domain.ports.input.board;

import es.umu.fium.pds.flowboard.domain.model.board.Board;
import es.umu.fium.pds.flowboard.domain.model.board.BoardId;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;
import es.umu.fium.pds.flowboard.domain.ports.input.board.commands.*;

import java.util.List;

public interface BoardService {
    Board createBoard(CreateBoardCommand cmd);

    Board renameBoard(RenameBoardCommand cmd);

    void deleteBoard(DeleteBoardCommand cmd);

    Board lockBoard(LockBoardCommand cmd);

    Board unlockBoard(UnlockBoardCommand cmd);

    Board addMember(AddMemberCommand cmd);

    Board changeMemberRole(ChangeMemberRoleCommand cmd);

    Board removeMember(RemoveMemberCommand cmd);

    Board addList(AddListCommand cmd);

    Board renameList(RenameListCommand cmd);

    Board removeList(RemoveListCommand cmd);

    Board moveList(MoveListCommand cmd);

    Board addCard(AddCardCommand cmd);

    Board removeCard(RemoveCardCommand cmd);

    Board moveCard(MoveCardCommand cmd);

    Board completeCard(CompleteCardCommand cmd);

    Board renameCard(RenameCardCommand cmd);

    Board changeCardDescription(ChangeCardDescriptionCommand cmd);

    Board addTagToCard(AddTagToCardCommand cmd);

    Board removeTagFromCard(RemoveTagFromCardCommand cmd);

    Board addSubTask(AddSubTaskCommand cmd);

    Board removeSubTask(RemoveSubTaskCommand cmd);

    Board updateSubTask(UpdateSubTaskCommand cmd);

    Board completeSubTask(CompleteSubTaskCommand cmd);

    Board uncompleteSubTask(UncompleteSubTaskCommand cmd);

    Board addCheckItem(AddCheckItemCommand cmd);

    Board removeCheckItem(RemoveCheckItemCommand cmd);

    Board checkItem(CheckItemCommand cmd);

    Board uncheckItem(UncheckItemCommand cmd);

    Board addTag(AddTagCommand cmd);

    Board removeTag(RemoveTagCommand cmd);

    Board renameTag(RenameTagCommand cmd);

    Board recolorTag(RecolorTagCommand cmd);

    Board getBoard(BoardId boardId);

    List<TaggedCardResult> getCardsByTag(BoardId boardId, String tagId);

    List<Board> getBoardsByUser(UserId userId);

    Board joinBoard(JoinBoardCommand cmd);

    void inviteByEmail(InviteByEmailCommand cmd);
}

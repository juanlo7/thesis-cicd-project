package es.umu.fium.pds.flowboard.adapters.rest.mappers.board;

import es.umu.fium.pds.flowboard.adapters.rest.dto.request.board.*;
import es.umu.fium.pds.flowboard.domain.model.board.BoardId;
import es.umu.fium.pds.flowboard.domain.model.board.card.*;
import es.umu.fium.pds.flowboard.domain.model.board.cardlist.CardListId;
import es.umu.fium.pds.flowboard.domain.model.board.tag.Tag;
import es.umu.fium.pds.flowboard.domain.model.board.tag.TagId;
import es.umu.fium.pds.flowboard.domain.model.user.User;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;
import es.umu.fium.pds.flowboard.domain.ports.input.board.commands.*;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class BoardCommandMapper {
    public CreateBoardCommand toCreateBoardCommand(CreateBoardRequestDTO dto, User user) {
        return new CreateBoardCommand(
                dto.name(),
                user.getId(),
                user.getEmail(),
                dto.finishedListTitle() == null ? "Done" : dto.finishedListTitle(),
                dto.defaultListTitle() == null ? "To Do" : dto.defaultListTitle(),
                dto.finishedListMaxSize() == null ? 50L : dto.finishedListMaxSize(),
                dto.defaultListMaxSize() == null ? 50L : dto.defaultListMaxSize()
        );
    }

    public RenameBoardCommand toRenameBoardCommand(String boardId, RenameBoardRequestDTO dto, UserId executedBy) {
        return new RenameBoardCommand(BoardId.of(boardId), dto.name(), executedBy);
    }

    public AddListCommand toAddListCommand(String boardId, AddListRequestDTO dto, UserId executedBy) {
        return new AddListCommand(BoardId.of(boardId), dto.name(), dto.maxSize(), executedBy);
    }

    public RenameListCommand toRenameListCommand(String boardId, String listId, RenameListRequestDTO dto, UserId executedBy) {
        return new RenameListCommand(BoardId.of(boardId), CardListId.of(listId), dto.name(), executedBy);
    }

    public RemoveListCommand toRemoveListCommand(String boardId, String listId, UserId executedBy) {
        return new RemoveListCommand(BoardId.of(boardId), CardListId.of(listId), executedBy);
    }

    public AddCardCommand toAddTaskCardCommand(String boardId, String listId, CreateTaskCardRequestDTO dto, UserId executedBy) {
        BoardId bId = BoardId.of(boardId);
        CardTask card = new CardTask(
                CardId.generate(),
                bId,
                dto.name(),
                dto.description() == null ? "" : dto.description()
        );
        return new AddCardCommand(bId, card, CardListId.of(listId), executedBy);
    }

    public AddCardCommand toAddChecklistCardCommand(String boardId, String listId, CreateChecklistCardRequestDTO dto, UserId executedBy) {
        BoardId bId = BoardId.of(boardId);
        CardChecklist card = new CardChecklist(
                CardId.generate(),
                bId,
                dto.name(),
                dto.description() == null ? "" : dto.description()
        );
        return new AddCardCommand(bId, card, CardListId.of(listId), executedBy);
    }

    public List<AddSubTaskCommand> toAddSubTaskCommands(String boardId, CardId cardId, List<CreateSubTaskRequestDTO> subTasks, UserId executedBy) {
        if (subTasks == null || subTasks.isEmpty()) {
            return List.of();
        }
        BoardId bId = BoardId.of(boardId);
        return subTasks.stream()
                .map(s -> new AddSubTaskCommand(
                        bId,
                        cardId,
                        new SubTask(
                                SubTaskId.generate(),
                                s.name(),
                                s.description() == null ? "" : s.description()
                        ),
                        executedBy
                ))
                .toList();
    }

    public List<AddCheckItemCommand> toAddCheckItemCommands(String boardId, CardId cardId, List<String> checkItems, UserId executedBy) {
        if (checkItems == null || checkItems.isEmpty()) {
            return List.of();
        }
        BoardId bId = BoardId.of(boardId);
        return checkItems.stream()
                .map(name -> new AddCheckItemCommand(
                        bId,
                        cardId,
                        new CheckItem(CheckItemId.generate(), name),
                        executedBy
                ))
                .toList();
    }

    public List<AddTagToCardCommand> toAddTagToCardCommands(String boardId, CardId cardId, List<String> tagIds, UserId executedBy) {
        if (tagIds == null || tagIds.isEmpty()) {
            return List.of();
        }
        BoardId bId = BoardId.of(boardId);
        return tagIds.stream()
                .map(tagId -> new AddTagToCardCommand(bId, cardId, TagId.of(tagId), executedBy))
                .toList();
    }

    public RenameCardCommand toRenameCardCommand(String boardId, String cardId, UpdateCardRequestDTO dto, UserId executedBy) {
        return new RenameCardCommand(BoardId.of(boardId), CardId.of(cardId), dto.name(), executedBy);
    }

    public ChangeCardDescriptionCommand toChangeCardDescriptionCommand(String boardId, String cardId, UpdateCardRequestDTO dto, UserId executedBy) {
        return new ChangeCardDescriptionCommand(
                BoardId.of(boardId),
                CardId.of(cardId),
                dto.description() == null ? "" : dto.description(),
                executedBy
        );
    }

    public RemoveCardCommand toRemoveCardCommand(String boardId, String listId, String cardId, UserId executedBy) {
        return new RemoveCardCommand(BoardId.of(boardId), CardId.of(cardId), CardListId.of(listId), executedBy);
    }

    public MoveCardCommand toMoveCardCommand(String boardId, String cardId, MoveCardRequestDTO dto, UserId executedBy) {
        return new MoveCardCommand(
                BoardId.of(boardId),
                CardId.of(cardId),
                CardListId.of(dto.sourceListId()),
                CardListId.of(dto.targetListId()),
                executedBy
        );
    }

    public CompleteCardCommand toCompleteCardCommand(String boardId, String cardId, CompleteCardRequestDTO dto, UserId executedBy) {
        return new CompleteCardCommand(
                BoardId.of(boardId),
                CardId.of(cardId),
                CardListId.of(dto.sourceListId()),
                executedBy
        );
    }

    public AddTagCommand toAddTagCommand(String boardId, AddTagRequestDTO dto, UserId executedBy) {
        return new AddTagCommand(BoardId.of(boardId), Tag.create(dto.name(), dto.colorHex()), executedBy);
    }

    public RemoveTagCommand toRemoveTagCommand(String boardId, String tagId, UserId executedBy) {
        return new RemoveTagCommand(BoardId.of(boardId), TagId.of(tagId), executedBy);
    }

    public RenameTagCommand toRenameTagCommand(String boardId, String tagId, RenameTagRequestDTO dto, UserId executedBy) {
        return new RenameTagCommand(BoardId.of(boardId), TagId.of(tagId), dto.name(), executedBy);
    }

    public RecolorTagCommand toRecolorTagCommand(String boardId, String tagId, RecolorTagRequestDTO dto, UserId executedBy) {
        return new RecolorTagCommand(BoardId.of(boardId), TagId.of(tagId), dto.colorHex(), executedBy);
    }

    public AddTagToCardCommand toAddTagToCardCommand(String boardId, String cardId, String tagId, UserId executedBy) {
        return new AddTagToCardCommand(BoardId.of(boardId), CardId.of(cardId), TagId.of(tagId), executedBy);
    }

    public RemoveTagFromCardCommand toRemoveTagFromCardCommand(String boardId, String cardId, String tagId, UserId executedBy) {
        return new RemoveTagFromCardCommand(BoardId.of(boardId), CardId.of(cardId), TagId.of(tagId), executedBy);
    }

    public MoveListCommand toMoveListCommand(String boardId, String listId, MoveListRequestDTO dto, UserId executedBy) {
        return new MoveListCommand(
                BoardId.of(boardId),
                CardListId.of(listId),
                dto.targetIndex(),
                executedBy
        );
    }

    public AddSubTaskCommand toAddSubTaskCommand(String boardId, String cardId, AddSubTaskRequestDTO dto, UserId executedBy) {
        return new AddSubTaskCommand(
                BoardId.of(boardId),
                CardId.of(cardId),
                new SubTask(SubTaskId.generate(), dto.name(), dto.description() == null ? "" : dto.description()),
                executedBy
        );
    }

    public RemoveSubTaskCommand toRemoveSubTaskCommand(String boardId, String cardId, String subTaskId, UserId executedBy) {
        return new RemoveSubTaskCommand(
                BoardId.of(boardId),
                CardId.of(cardId),
                SubTaskId.of(subTaskId),
                executedBy
        );
    }

    public UpdateSubTaskCommand toUpdateSubTaskCommand(
            String boardId,
            String cardId,
            String subTaskId,
            UpdateSubTaskRequestDTO dto,
            UserId executedBy
    ) {
        return new UpdateSubTaskCommand(
                BoardId.of(boardId),
                CardId.of(cardId),
                SubTaskId.of(subTaskId),
                dto.name(),
                dto.description() == null ? "" : dto.description(),
                executedBy
        );
    }

    public CompleteSubTaskCommand toCompleteSubTaskCommand(String boardId, String cardId, String subTaskId, UserId executedBy) {
        return new CompleteSubTaskCommand(
                BoardId.of(boardId),
                CardId.of(cardId),
                SubTaskId.of(subTaskId),
                executedBy
        );
    }

    public UncompleteSubTaskCommand toUncompleteSubTaskCommand(String boardId, String cardId, String subTaskId, UserId executedBy) {
        return new UncompleteSubTaskCommand(
                BoardId.of(boardId),
                CardId.of(cardId),
                SubTaskId.of(subTaskId),
                executedBy
        );
    }

    public AddCheckItemCommand toAddCheckItemCommand(String boardId, String cardId, AddCheckItemRequestDTO dto, UserId executedBy) {
        return new AddCheckItemCommand(
                BoardId.of(boardId),
                CardId.of(cardId),
                new CheckItem(CheckItemId.generate(), dto.name()),
                executedBy
        );
    }

    public RemoveCheckItemCommand toRemoveCheckItemCommand(String boardId, String cardId, String checkItemId, UserId executedBy) {
        return new RemoveCheckItemCommand(
                BoardId.of(boardId),
                CardId.of(cardId),
                CheckItemId.of(checkItemId),
                executedBy
        );
    }

    public CheckItemCommand toCheckItemCommand(String boardId, String cardId, String checkItemId, UserId executedBy) {
        return new CheckItemCommand(
                BoardId.of(boardId),
                CardId.of(cardId),
                CheckItemId.of(checkItemId),
                executedBy
        );
    }

    public UncheckItemCommand toUncheckItemCommand(String boardId, String cardId, String checkItemId, UserId executedBy) {
        return new UncheckItemCommand(
                BoardId.of(boardId),
                CardId.of(cardId),
                CheckItemId.of(checkItemId),
                executedBy
        );
    }

    public LockBoardCommand toLockBoardCommand(String boardId, UserId executedBy) {
        return new LockBoardCommand(BoardId.of(boardId), executedBy);
    }

    public UnlockBoardCommand toUnlockBoardCommand(String boardId, UserId executedBy) {
        return new UnlockBoardCommand(BoardId.of(boardId), executedBy);
    }
}

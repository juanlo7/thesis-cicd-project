package es.umu.fium.pds.flowboard.application.usecases.board;

import es.umu.fium.pds.flowboard.domain.events.board.BoardDeletedEvent;
import es.umu.fium.pds.flowboard.domain.exceptions.BoardNotFoundException;
import es.umu.fium.pds.flowboard.domain.exceptions.TagNotFoundException;
import es.umu.fium.pds.flowboard.domain.model.board.Board;
import es.umu.fium.pds.flowboard.domain.model.board.BoardId;
import es.umu.fium.pds.flowboard.domain.model.board.card.Card;
import es.umu.fium.pds.flowboard.domain.model.board.cardlist.CardList;
import es.umu.fium.pds.flowboard.domain.model.board.cardlist.CardListId;
import es.umu.fium.pds.flowboard.domain.model.board.tag.TagId;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;
import es.umu.fium.pds.flowboard.domain.ports.input.board.BoardService;
import es.umu.fium.pds.flowboard.domain.ports.input.board.TaggedCardResult;
import es.umu.fium.pds.flowboard.domain.ports.input.board.commands.*;
import es.umu.fium.pds.flowboard.domain.ports.output.external.MailSender;
import es.umu.fium.pds.flowboard.domain.ports.output.persistence.BoardRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class BoardServiceImpl implements BoardService {
    private static final Logger log = LoggerFactory.getLogger(BoardServiceImpl.class);
    private final BoardRepository boardRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final MailSender mailSender;

    public BoardServiceImpl(BoardRepository boardRepository,
                            ApplicationEventPublisher eventPublisher,
                            MailSender mailSender) {
        this.boardRepository = boardRepository;
        this.eventPublisher = eventPublisher;
        this.mailSender = mailSender;
    }

    @Override
    public Board createBoard(CreateBoardCommand cmd) {
        log.info("Creando tablero '{}' por usuario {}", cmd.name(), cmd.executedBy());
        Board board = new Board(
                BoardId.generate(),
                cmd.name(),
                cmd.executedBy(),
                cmd.ownerEmail(),
                cmd.finishedListTitle(),
                cmd.defaultListTitle(),
                cmd.finishedListMaxSize(),
                cmd.defaultListMaxSize()
        );
        Board saved = boardRepository.save(board);
        publishEvents(board);
        return saved;
    }

    @Override
    public Board renameBoard(RenameBoardCommand cmd) {
        log.info("Renombrando tablero {} por usuario {}", cmd.boardId(), cmd.executedBy());
        Board board = findBoardOrThrow(cmd.boardId());
        board.rename(cmd.newName(), cmd.executedBy());
        Board saved = boardRepository.save(board);
        publishEvents(board);
        return saved;
    }

    @Override
    public void deleteBoard(DeleteBoardCommand cmd) {
        log.info("Eliminando tablero {} por usuario {}", cmd.boardId(), cmd.executedBy());
        Board board = findBoardOrThrow(cmd.boardId());
        boardRepository.delete(board);
        eventPublisher.publishEvent(new BoardDeletedEvent(cmd.boardId(), board.getName(), cmd.executedBy()));
    }

    @Override
    public Board lockBoard(LockBoardCommand cmd) {
        log.info("Bloqueando tablero {} por usuario {}", cmd.boardId(), cmd.executedBy());
        Board board = findBoardOrThrow(cmd.boardId());
        board.lock(cmd.executedBy());
        Board saved = boardRepository.save(board);
        publishEvents(board);
        return saved;
    }

    @Override
    public Board unlockBoard(UnlockBoardCommand cmd) {
        log.info("Desbloqueando tablero {} por usuario {}", cmd.boardId(), cmd.executedBy());
        Board board = findBoardOrThrow(cmd.boardId());
        board.unlock(cmd.executedBy());
        Board saved = boardRepository.save(board);
        publishEvents(board);
        return saved;
    }

    @Override
    public Board addMember(AddMemberCommand cmd) {
        log.info("Añadiendo usuario {} con rol {} al tablero {} por usuario {}",
                cmd.targetUserId(), cmd.role(), cmd.boardId(), cmd.executedBy());
        Board board = findBoardOrThrow(cmd.boardId());
        board.addMember(cmd.targetUserId(), cmd.role(), cmd.email(), cmd.executedBy());
        Board saved = boardRepository.save(board);
        publishEvents(board);
        return saved;
    }

    @Override
    public Board changeMemberRole(ChangeMemberRoleCommand cmd) {
        log.info("Cambiando rol de usuario {} a {} en tablero {} por usuario {}",
                cmd.targetUserId(), cmd.newRole(), cmd.boardId(), cmd.executedBy());
        Board board = findBoardOrThrow(cmd.boardId());
        board.changeMemberRole(cmd.targetUserId(), cmd.newRole(), cmd.email(), cmd.executedBy());
        Board saved = boardRepository.save(board);
        publishEvents(board);
        return saved;
    }

    @Override
    public Board removeMember(RemoveMemberCommand cmd) {
        log.info("Eliminando usuario {} del tablero {} por usuario {}",
                cmd.targetUserId(), cmd.boardId(), cmd.executedBy());
        Board board = findBoardOrThrow(cmd.boardId());
        board.removeMember(cmd.targetUserId(), cmd.email(), cmd.executedBy());
        Board saved = boardRepository.save(board);
        publishEvents(board);
        return saved;
    }

    @Override
    public Board addList(AddListCommand cmd) {
        log.info("Añadiendo lista '{}' al tablero {} por usuario {}",
                cmd.listName(), cmd.boardId(), cmd.executedBy());
        Board board = findBoardOrThrow(cmd.boardId());
        CardList newList = new CardList(CardListId.generate(), cmd.listName(), cmd.maxSize());
        board.addList(newList, cmd.executedBy());
        Board saved = boardRepository.save(board);
        publishEvents(board);
        return saved;
    }

    @Override
    public Board renameList(RenameListCommand cmd) {
        log.info("Renombrando lista {} en tablero {} por usuario {}",
                cmd.listId(), cmd.boardId(), cmd.executedBy());
        Board board = findBoardOrThrow(cmd.boardId());
        board.renameList(cmd.listId(), cmd.newName(), cmd.executedBy());
        Board saved = boardRepository.save(board);
        publishEvents(board);
        return saved;
    }

    @Override
    public Board removeList(RemoveListCommand cmd) {
        log.info("Eliminando lista {} del tablero {} por usuario {}",
                cmd.listId(), cmd.boardId(), cmd.executedBy());
        Board board = findBoardOrThrow(cmd.boardId());
        board.removeList(cmd.listId(), cmd.executedBy());
        Board saved = boardRepository.save(board);
        publishEvents(board);
        return saved;
    }

    @Override
    public Board addCard(AddCardCommand cmd) {
        log.info("Añadiendo tarjeta {} a lista {} en tablero {} por usuario {}",
                cmd.card().getId(), cmd.listId(), cmd.boardId(), cmd.executedBy());
        Board board = findBoardOrThrow(cmd.boardId());
        board.addCard(cmd.card(), cmd.listId(), cmd.executedBy());
        Board saved = boardRepository.save(board);
        publishEvents(board);
        return saved;
    }

    @Override
    public Board removeCard(RemoveCardCommand cmd) {
        log.info("Eliminando tarjeta {} de lista {} en tablero {} por usuario {}",
                cmd.cardId(), cmd.listId(), cmd.boardId(), cmd.executedBy());
        Board board = findBoardOrThrow(cmd.boardId());
        board.removeCard(cmd.cardId(), cmd.listId(), cmd.executedBy());
        Board saved = boardRepository.save(board);
        publishEvents(board);
        return saved;
    }

    @Override
    public Board moveList(MoveListCommand cmd) {
        log.info("Moviendo lista {} a índice {} en tablero {} por usuario {}",
                cmd.listId(), cmd.targetIndex(), cmd.boardId(), cmd.executedBy());
        Board board = findBoardOrThrow(cmd.boardId());
        board.moveList(cmd.listId(), cmd.targetIndex(), cmd.executedBy());
        Board saved = boardRepository.save(board);
        publishEvents(board);
        return saved;
    }

    @Override
    public Board moveCard(MoveCardCommand cmd) {
        log.info("Moviendo tarjeta {} de {} a {} en tablero {} por usuario {}",
                cmd.cardId(), cmd.sourceListId(), cmd.targetListId(), cmd.boardId(), cmd.executedBy());
        Board board = findBoardOrThrow(cmd.boardId());
        board.moveCard(cmd.cardId(), cmd.sourceListId(), cmd.targetListId(), cmd.executedBy());
        Board saved = boardRepository.save(board);
        publishEvents(board);
        return saved;
    }

    @Override
    public Board completeCard(CompleteCardCommand cmd) {
        log.info("Completando tarjeta {} en tablero {} por usuario {}",
                cmd.cardId(), cmd.boardId(), cmd.executedBy());
        Board board = findBoardOrThrow(cmd.boardId());
        board.completeCard(cmd.cardId(), cmd.sourceListId(), cmd.executedBy());
        Board saved = boardRepository.save(board);
        publishEvents(board);
        return saved;
    }

    @Override
    public Board renameCard(RenameCardCommand cmd) {
        log.info("Renombrando tarjeta {} en tablero {} por usuario {}",
                cmd.cardId(), cmd.boardId(), cmd.executedBy());
        Board board = findBoardOrThrow(cmd.boardId());
        board.renameCard(cmd.cardId(), cmd.newName(), cmd.executedBy());
        Board saved = boardRepository.save(board);
        publishEvents(board);
        return saved;
    }

    @Override
    public Board changeCardDescription(ChangeCardDescriptionCommand cmd) {
        log.info("Cambiando descripción de tarjeta {} en tablero {} por usuario {}",
                cmd.cardId(), cmd.boardId(), cmd.executedBy());
        Board board = findBoardOrThrow(cmd.boardId());
        board.changeCardDescription(cmd.cardId(), cmd.newDescription(), cmd.executedBy());
        Board saved = boardRepository.save(board);
        publishEvents(board);
        return saved;
    }

    @Override
    public Board addTagToCard(AddTagToCardCommand cmd) {
        log.info("Añadiendo tag {} a tarjeta {} en tablero {} por usuario {}",
                cmd.tagId(), cmd.cardId(), cmd.boardId(), cmd.executedBy());
        Board board = findBoardOrThrow(cmd.boardId());
        board.addTagToCard(cmd.cardId(), cmd.tagId(), cmd.executedBy());
        Board saved = boardRepository.save(board);
        publishEvents(board);
        return saved;
    }

    @Override
    public Board removeTagFromCard(RemoveTagFromCardCommand cmd) {
        log.info("Eliminando tag {} de tarjeta {} en tablero {} por usuario {}",
                cmd.tagId(), cmd.cardId(), cmd.boardId(), cmd.executedBy());
        Board board = findBoardOrThrow(cmd.boardId());
        board.removeTagFromCard(cmd.cardId(), cmd.tagId(), cmd.executedBy());
        Board saved = boardRepository.save(board);
        publishEvents(board);
        return saved;
    }

    @Override
    public Board addSubTask(AddSubTaskCommand cmd) {
        log.info("Añadiendo subtarea {} a tarjeta {} en tablero {} por usuario {}",
                cmd.subTask().getId(), cmd.cardId(), cmd.boardId(), cmd.executedBy());
        Board board = findBoardOrThrow(cmd.boardId());
        board.addSubTask(cmd.cardId(), cmd.subTask(), cmd.executedBy());
        Board saved = boardRepository.save(board);
        publishEvents(board);
        return saved;
    }

    @Override
    public Board removeSubTask(RemoveSubTaskCommand cmd) {
        log.info("Eliminando subtarea {} de tarjeta {} en tablero {} por usuario {}",
                cmd.subTaskId(), cmd.cardId(), cmd.boardId(), cmd.executedBy());
        Board board = findBoardOrThrow(cmd.boardId());
        board.removeSubTask(cmd.cardId(), cmd.subTaskId(), cmd.executedBy());
        Board saved = boardRepository.save(board);
        publishEvents(board);
        return saved;
    }

    @Override
    public Board updateSubTask(UpdateSubTaskCommand cmd) {
        log.info("Actualizando subtarea {} de tarjeta {} en tablero {} por usuario {}",
                cmd.subTaskId(), cmd.cardId(), cmd.boardId(), cmd.executedBy());
        Board board = findBoardOrThrow(cmd.boardId());
        board.updateSubTask(cmd.cardId(), cmd.subTaskId(), cmd.newName(), cmd.newDescription(), cmd.executedBy());
        Board saved = boardRepository.save(board);
        publishEvents(board);
        return saved;
    }

    @Override
    public Board completeSubTask(CompleteSubTaskCommand cmd) {
        log.info("Completando subtarea {} de tarjeta {} en tablero {} por usuario {}",
                cmd.subTaskId(), cmd.cardId(), cmd.boardId(), cmd.executedBy());
        Board board = findBoardOrThrow(cmd.boardId());
        board.completeSubTask(cmd.cardId(), cmd.subTaskId(), cmd.executedBy());
        Board saved = boardRepository.save(board);
        publishEvents(board);
        return saved;
    }

    @Override
    public Board uncompleteSubTask(UncompleteSubTaskCommand cmd) {
        log.info("Desmarcando subtarea {} de tarjeta {} en tablero {} por usuario {}",
                cmd.subTaskId(), cmd.cardId(), cmd.boardId(), cmd.executedBy());
        Board board = findBoardOrThrow(cmd.boardId());
        board.uncompleteSubTask(cmd.cardId(), cmd.subTaskId(), cmd.executedBy());
        Board saved = boardRepository.save(board);
        publishEvents(board);
        return saved;
    }

    @Override
    public Board addCheckItem(AddCheckItemCommand cmd) {
        log.info("Añadiendo check item {} a tarjeta {} en tablero {} por usuario {}",
                cmd.checkItem().getId(), cmd.cardId(), cmd.boardId(), cmd.executedBy());
        Board board = findBoardOrThrow(cmd.boardId());
        board.addCheckItem(cmd.cardId(), cmd.checkItem(), cmd.executedBy());
        Board saved = boardRepository.save(board);
        publishEvents(board);
        return saved;
    }

    @Override
    public Board removeCheckItem(RemoveCheckItemCommand cmd) {
        log.info("Eliminando check item {} de tarjeta {} en tablero {} por usuario {}",
                cmd.checkItemId(), cmd.cardId(), cmd.boardId(), cmd.executedBy());
        Board board = findBoardOrThrow(cmd.boardId());
        board.removeCheckItem(cmd.cardId(), cmd.checkItemId(), cmd.executedBy());
        Board saved = boardRepository.save(board);
        publishEvents(board);
        return saved;
    }

    @Override
    public Board checkItem(CheckItemCommand cmd) {
        log.info("Marcando check item {} de tarjeta {} en tablero {} por usuario {}",
                cmd.checkItemId(), cmd.cardId(), cmd.boardId(), cmd.executedBy());
        Board board = findBoardOrThrow(cmd.boardId());
        board.checkItem(cmd.cardId(), cmd.checkItemId(), cmd.executedBy());
        Board saved = boardRepository.save(board);
        publishEvents(board);
        return saved;
    }

    @Override
    public Board uncheckItem(UncheckItemCommand cmd) {
        log.info("Desmarcando check item {} de tarjeta {} en tablero {} por usuario {}",
                cmd.checkItemId(), cmd.cardId(), cmd.boardId(), cmd.executedBy());
        Board board = findBoardOrThrow(cmd.boardId());
        board.uncheckItem(cmd.cardId(), cmd.checkItemId(), cmd.executedBy());
        Board saved = boardRepository.save(board);
        publishEvents(board);
        return saved;
    }

    @Override
    public Board addTag(AddTagCommand cmd) {
        log.info("Añadiendo tag '{}' al tablero {} por usuario {}",
                cmd.tag().name(), cmd.boardId(), cmd.executedBy());
        Board board = findBoardOrThrow(cmd.boardId());
        board.addTag(cmd.tag(), cmd.executedBy());
        Board saved = boardRepository.save(board);
        publishEvents(board);
        return saved;
    }

    @Override
    public Board removeTag(RemoveTagCommand cmd) {
        log.info("Eliminando tag {} del tablero {} por usuario {}",
                cmd.tagId(), cmd.boardId(), cmd.executedBy());
        Board board = findBoardOrThrow(cmd.boardId());
        board.removeTag(cmd.tagId(), cmd.executedBy());
        Board saved = boardRepository.save(board);
        publishEvents(board);
        return saved;
    }

    @Override
    public Board renameTag(RenameTagCommand cmd) {
        log.info("Renombrando tag {} en tablero {} por usuario {}",
                cmd.tagId(), cmd.boardId(), cmd.executedBy());
        Board board = findBoardOrThrow(cmd.boardId());
        board.renameTag(cmd.tagId(), cmd.newName(), cmd.executedBy());
        Board saved = boardRepository.save(board);
        publishEvents(board);
        return saved;
    }

    @Override
    public Board recolorTag(RecolorTagCommand cmd) {
        log.info("Recoloreando tag {} en tablero {} por usuario {}",
                cmd.tagId(), cmd.boardId(), cmd.executedBy());
        Board board = findBoardOrThrow(cmd.boardId());
        board.recolorTag(cmd.tagId(), cmd.newColor(), cmd.executedBy());
        Board saved = boardRepository.save(board);
        publishEvents(board);
        return saved;
    }

    @Override
    public Board getBoard(BoardId boardId) {
        return findBoardOrThrow(boardId);
    }

    @Override
    public List<TaggedCardResult> getCardsByTag(BoardId boardId, String tagId) {
        findBoardOrThrow(boardId);
        TagId requestedTagId = TagId.of(tagId);

        if (!boardRepository.existsTagInBoard(boardId, requestedTagId)) {
            throw new TagNotFoundException(requestedTagId);
        }

        return boardRepository.findTaggedCards(boardId, requestedTagId);
    }

    @Override
    public List<Board> getBoardsByUser(UserId userId) {
        return boardRepository.findByMember(userId);
    }

    @Override
    public Board joinBoard(JoinBoardCommand cmd) {
        log.info("Uniendo usuario {} al tablero {}", cmd.userId(), cmd.boardId());
        Board board = findBoardOrThrow(cmd.boardId());
        board.addMember(cmd.userId(), es.umu.fium.pds.flowboard.domain.model.user.BoardRole.WRITER, cmd.email(), cmd.userId());
        Board saved = boardRepository.save(board);
        publishEvents(board);
        return saved;
    }

    @Override
    public void inviteByEmail(InviteByEmailCommand cmd) {
        log.info("Invitando a {} al tablero {} por usuario {}", cmd.targetEmail(), cmd.boardId(), cmd.executedBy());
        Board board = findBoardOrThrow(cmd.boardId());
        if (!board.isMember(cmd.executedBy())) {
            throw new IllegalStateException("Solo los miembros del tablero pueden invitar a otros");
        }
        mailSender.sendBoardInvitation(
                cmd.targetEmail().getValue(),
                cmd.inviterName(),
                board.getName(),
                board.getId().value()
        );
    }

    private Board findBoardOrThrow(BoardId boardId) {
        return boardRepository.findById(boardId)
                .orElseThrow(() -> {
                    log.warn("Tablero {} no encontrado", boardId);
                    return new BoardNotFoundException(boardId);
                });
    }

    private void publishEvents(Board board) {
        board.pullDomainEvents().forEach(eventPublisher::publishEvent);
    }
}

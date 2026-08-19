package es.umu.fium.pds.flowboard.domain.ports.output.persistence;

import es.umu.fium.pds.flowboard.domain.model.board.Board;
import es.umu.fium.pds.flowboard.domain.model.board.BoardId;
import es.umu.fium.pds.flowboard.domain.model.board.card.Card;
import es.umu.fium.pds.flowboard.domain.model.board.tag.TagId;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;

import es.umu.fium.pds.flowboard.domain.ports.input.board.TaggedCardResult;

import java.util.List;
import java.util.Optional;

public interface BoardRepository {
    Board save(Board board);
    Optional<Board> findById(BoardId boardId);
    List<Board> findByMember(UserId userId);
    List<TaggedCardResult> findTaggedCards(BoardId boardId, TagId tagId);
    boolean existsTagInBoard(BoardId boardId, TagId tagId);
    void delete(Board board);
}

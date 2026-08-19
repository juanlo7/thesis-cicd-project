package es.umu.fium.pds.flowboard.adapters.jpa;

import es.umu.fium.pds.flowboard.adapters.jpa.entity.board.BoardEntity;
import es.umu.fium.pds.flowboard.adapters.jpa.mappers.board.BoardEntityMapper;
import es.umu.fium.pds.flowboard.adapters.jpa.mappers.board.BoardEntitySynchronizer;
import es.umu.fium.pds.flowboard.adapters.jpa.mappers.board.CardEntityMapper;
import es.umu.fium.pds.flowboard.adapters.jpa.repository.BoardJpaRepository;
import es.umu.fium.pds.flowboard.domain.model.board.Board;
import es.umu.fium.pds.flowboard.domain.model.board.BoardId;
import es.umu.fium.pds.flowboard.domain.model.board.card.Card;
import es.umu.fium.pds.flowboard.domain.ports.input.board.TaggedCardResult;
import es.umu.fium.pds.flowboard.domain.model.board.tag.TagId;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;
import es.umu.fium.pds.flowboard.domain.ports.output.persistence.BoardRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Component
public class BoardRepositoryImpl implements BoardRepository {
    private final BoardJpaRepository jpaRepository;
    private final BoardEntityMapper boardEntityMapper;
    private final BoardEntitySynchronizer boardEntitySynchronizer;
    private final CardEntityMapper cardEntityMapper;

    public BoardRepositoryImpl(
            BoardJpaRepository jpaRepository,
            BoardEntityMapper boardEntityMapper,
            BoardEntitySynchronizer boardEntitySynchronizer,
            CardEntityMapper cardEntityMapper
    ) {
        this.jpaRepository = jpaRepository;
        this.boardEntityMapper = boardEntityMapper;
        this.boardEntitySynchronizer = boardEntitySynchronizer;
        this.cardEntityMapper = cardEntityMapper;
    }

    @Override
    @Transactional
    public Board save(Board board) {
        BoardEntity managed = jpaRepository.findById(board.getId().value())
                .orElseGet(() -> boardEntityMapper.toEntity(board));
        if (jpaRepository.existsById(board.getId().value())) {
            boardEntitySynchronizer.synchronize(board, managed);
        }
        BoardEntity saved = jpaRepository.saveAndFlush(managed);
        return boardEntityMapper.toDomain(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Board> findById(BoardId boardId) {
        return jpaRepository.findById(boardId.value())
                .map(boardEntityMapper::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Board> findByMember(UserId userId) {
        return jpaRepository.findByMemberUserId(userId.value())
                .stream()
                .map(boardEntityMapper::toDomain)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<TaggedCardResult> findTaggedCards(BoardId boardId, TagId tagId) {
        return jpaRepository.findTaggedCardsProjection(boardId.value(), tagId.value())
                .stream()
                .map(proj -> new TaggedCardResult(
                        proj.listId(),
                        proj.listTitle(),
                        cardEntityMapper.toDomain(proj.card())
                ))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsTagInBoard(BoardId boardId, TagId tagId) {
        return jpaRepository.existsTagInBoard(boardId.value(), tagId.value());
    }

    @Override
    @Transactional
    public void delete(Board board) {
        jpaRepository.findById(board.getId().value()).ifPresent(managed -> {
            boardEntitySynchronizer.prepareForDeletion(managed);
            jpaRepository.delete(managed);
        });
    }
}

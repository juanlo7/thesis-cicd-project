package es.umu.fium.pds.flowboard.adapters.jpa;

import es.umu.fium.pds.flowboard.adapters.jpa.repository.GlobalHistoryEntryJpaRepository;
import es.umu.fium.pds.flowboard.adapters.jpa.mappers.history.GlobalHistoryEntryEntityMapper;
import es.umu.fium.pds.flowboard.domain.model.board.BoardId;
import es.umu.fium.pds.flowboard.domain.model.history.GlobalHistoryEntry;
import es.umu.fium.pds.flowboard.domain.ports.output.persistence.GlobalHistoryRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class GlobalHistoryRepositoryImpl implements GlobalHistoryRepository {

    private final GlobalHistoryEntryJpaRepository jpaRepository;
    private final GlobalHistoryEntryEntityMapper mapper;

    public GlobalHistoryRepositoryImpl(GlobalHistoryEntryJpaRepository jpaRepository,
                                       GlobalHistoryEntryEntityMapper mapper) {
        this.jpaRepository = jpaRepository;
        this.mapper = mapper;
    }

    @Override
    public void save(GlobalHistoryEntry entry) {
        jpaRepository.save(mapper.toEntity(entry));
    }

    @Override
    public Page<GlobalHistoryEntry> findByBoardId(BoardId boardId, Pageable pageable) {
        return jpaRepository.findByBoardId(boardId.value(), pageable)
                .map(mapper::toDomain);
    }

    @Override
    public List<GlobalHistoryEntry> findAll() {
        return jpaRepository.findAllByOrderByOccurredAtDesc()
                .stream()
                .map(mapper::toDomain)
                .toList();
    }
}

package es.umu.fium.pds.flowboard.adapters.jpa.repository;

import es.umu.fium.pds.flowboard.adapters.jpa.entity.history.GlobalHistoryEntryEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface GlobalHistoryEntryJpaRepository extends JpaRepository<GlobalHistoryEntryEntity, String> {
    Page<GlobalHistoryEntryEntity> findByBoardId(String boardId, Pageable pageable);
    List<GlobalHistoryEntryEntity> findAllByOrderByOccurredAtDesc();
}

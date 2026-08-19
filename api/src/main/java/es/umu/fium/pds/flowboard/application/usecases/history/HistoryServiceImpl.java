package es.umu.fium.pds.flowboard.application.usecases.history;

import es.umu.fium.pds.flowboard.domain.model.board.BoardId;
import es.umu.fium.pds.flowboard.domain.model.history.GlobalHistoryEntry;
import es.umu.fium.pds.flowboard.domain.ports.input.history.HistoryService;
import es.umu.fium.pds.flowboard.domain.ports.output.persistence.GlobalHistoryRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.Objects;

@Service
public class HistoryServiceImpl implements HistoryService {
    private final GlobalHistoryRepository globalHistoryRepository;

    public HistoryServiceImpl(GlobalHistoryRepository globalHistoryRepository) {
        this.globalHistoryRepository = globalHistoryRepository;
    }

    @Override
    public Page<GlobalHistoryEntry> getBoardHistory(BoardId boardId, Pageable pageable) {
        Objects.requireNonNull(boardId, "boardId no puede ser null");
        Objects.requireNonNull(pageable, "pageable no puede ser null");
        return globalHistoryRepository.findByBoardId(boardId, pageable);
    }
}

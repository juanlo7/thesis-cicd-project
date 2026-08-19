package es.umu.fium.pds.flowboard.domain.ports.input.history;

import es.umu.fium.pds.flowboard.domain.model.board.BoardId;
import es.umu.fium.pds.flowboard.domain.model.history.GlobalHistoryEntry;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface HistoryService {
    Page<GlobalHistoryEntry> getBoardHistory(BoardId boardId, Pageable pageable);
}

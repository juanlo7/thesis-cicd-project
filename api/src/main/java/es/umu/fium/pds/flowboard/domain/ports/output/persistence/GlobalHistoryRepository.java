package es.umu.fium.pds.flowboard.domain.ports.output.persistence;

import es.umu.fium.pds.flowboard.domain.model.board.BoardId;
import es.umu.fium.pds.flowboard.domain.model.history.GlobalHistoryEntry;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

//Contrato de salida del historial global de eventos
public interface GlobalHistoryRepository {

    void save(GlobalHistoryEntry entry);

    Page<GlobalHistoryEntry> findByBoardId(BoardId boardId, Pageable pageable);

    List<GlobalHistoryEntry> findAll();
}

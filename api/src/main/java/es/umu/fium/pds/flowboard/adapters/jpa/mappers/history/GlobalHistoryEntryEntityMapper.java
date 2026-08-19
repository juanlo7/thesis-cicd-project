package es.umu.fium.pds.flowboard.adapters.jpa.mappers.history;

import es.umu.fium.pds.flowboard.adapters.jpa.entity.history.GlobalHistoryEntryEntity;
import es.umu.fium.pds.flowboard.domain.model.board.BoardId;
import es.umu.fium.pds.flowboard.domain.model.history.GlobalHistoryEntry;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;
import org.springframework.stereotype.Component;

@Component
public class GlobalHistoryEntryEntityMapper {

    // toDomain — reconstruye la entrada del historial desde la entidad JPA
    public GlobalHistoryEntry toDomain(GlobalHistoryEntryEntity entity) {
        return GlobalHistoryEntry.reconstitute(
                entity.getEntryId(),
                entity.getEventType(),
                entity.getBoardId() != null ? BoardId.of(entity.getBoardId()) : null,
                UserId.of(entity.getExecutedBy()),
                entity.getDescription(),
                entity.getOccurredAt()
        );
    }

    // toEntity — convierte la entrada del historial a entidad JPA
    public GlobalHistoryEntryEntity toEntity(GlobalHistoryEntry entry) {
        return new GlobalHistoryEntryEntity(
                entry.getEntryId(),
                entry.getEventType(),
                entry.getBoardId() != null ? entry.getBoardId().value() : null,
                entry.getExecutedBy().value(),
                entry.getDescription(),
                entry.getOccurredAt()
        );
    }
}
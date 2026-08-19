package es.umu.fium.pds.flowboard.domain.model.history;

import es.umu.fium.pds.flowboard.domain.events.DomainEvent;
import es.umu.fium.pds.flowboard.domain.model.board.BoardId;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;

import java.time.LocalDateTime;
import java.util.Objects;

//Entrada inmutable en el historial global de acciones.
//Se crea a partir de un DomainEvent
public class GlobalHistoryEntry {

    private static final String EVENT_NULL = "DomainEvent no puede ser null";

    private final String        entryId;
    private final String        eventType;
    private final BoardId       boardId;
    private final UserId        executedBy;
    private final String        description;
    private final LocalDateTime occurredAt;

    //Constructor es a partir de un DomainEvent.
    public GlobalHistoryEntry(DomainEvent event) {
        Objects.requireNonNull(event, EVENT_NULL);

        this.entryId     = event.getEventId();
        this.eventType   = event.getEventType();
        this.boardId     = event.getBoardId();
        this.executedBy  = event.getExecutedBy();
        this.description = event.buildDescription();
        this.occurredAt  = event.getOccurredAt();
    }

    public static GlobalHistoryEntry reconstitute(String entryId, String eventType,
                                                  BoardId boardId, UserId executedBy,
                                                  String description, LocalDateTime occurredAt) {
        return new GlobalHistoryEntry(entryId, eventType, boardId, executedBy, description, occurredAt);
    }
    private GlobalHistoryEntry(String entryId, String eventType,
                               BoardId boardId, UserId executedBy,
                               String description, LocalDateTime occurredAt) {
        this.entryId = entryId;
        this.eventType = eventType;
        this.boardId = boardId;
        this.executedBy = executedBy;
        this.description = description;
        this.occurredAt = occurredAt;
    }

    //GETTERS
    public String        getEntryId()     { return entryId; }
    public String        getEventType()   { return eventType; }
    public BoardId       getBoardId()     { return boardId; }
    public UserId        getExecutedBy()  { return executedBy; }
    public String        getDescription() { return description; }
    public LocalDateTime getOccurredAt()  { return occurredAt; }


    @Override
    public String toString() {
        return "GlobalHistoryEntry{" +
                "entryId='"     + entryId     + '\'' +
                ", eventType='" + eventType   + '\'' +
                ", boardId="    + boardId     +
                ", executedBy=" + executedBy  +
                ", description='"+ description + '\'' +
                ", occurredAt=" + occurredAt  +
                '}';
    }


}
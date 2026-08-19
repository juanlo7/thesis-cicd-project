package es.umu.fium.pds.flowboard.domain.events;

import es.umu.fium.pds.flowboard.domain.model.board.BoardId;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;

import java.time.LocalDateTime;
import java.util.UUID;

//Clase base abstracta para todos los eventos de dominio.

//Ciclo de vida:
//Board crea el evento en un método de dominio.
//Lo registra con registerEvent() heredado de AggregateRoot.
//El servicio lo recoge con pullDomainEvents() tras persistir.
//El servicio lo publica con ApplicationEventPublisher.
//GlobalDomainEventListener lo recibe y lo persiste en GlobalHistoryEntry.

public abstract class DomainEvent {

    private final String eventId;
    private final LocalDateTime occurredAt;
    private final UserId executedBy;

    protected DomainEvent(UserId executedBy) {
        if (executedBy == null)
            throw new IllegalArgumentException("ExecutedBy no puede ser null");

        this.eventId    = UUID.randomUUID().toString();
        this.occurredAt = LocalDateTime.now();
        this.executedBy = executedBy;
    }

    //Métodos abstractos

    public abstract String getEventType();

    public abstract BoardId getBoardId();

    public abstract String buildDescription();

   //Getters

    public String getEventId() {
        return eventId;
    }

    public LocalDateTime getOccurredAt() {
        return occurredAt;
    }

    public UserId getExecutedBy() {
        return executedBy;
    }

    @Override
    public String toString() {
        return "DomainEvent{" +
                "eventType='"  + getEventType() + '\'' +
                ", eventId='"  + eventId        + '\'' +
                ", boardId='"  + getBoardId()   + '\'' +
                ", executedBy=" + executedBy    +
                ", occurredAt=" + occurredAt    +
                '}';
    }
}
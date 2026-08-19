package es.umu.fium.pds.flowboard.adapters.jpa.entity.history;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "global_history_entry",
        indexes = {
                //Historial de un tablero por fecha
                @Index(name = "idx_history_board_date",
                        columnList = "board_id, occurred_at DESC"),

                //Historial por usuario
                @Index(name = "idx_history_executed_by",
                        columnList = "executed_by")
        }
)
public class GlobalHistoryEntryEntity {

    @Id
    private String entryId;

    private String eventType;

    // Puede ser null para eventos de usuario sin tablero asociado
    private String boardId;

    private String executedBy;

    private String description;

    private LocalDateTime occurredAt;

    public GlobalHistoryEntryEntity() {
    }

    public GlobalHistoryEntryEntity(String entryId, String eventType, String boardId,
                                    String executedBy, String description,
                                    LocalDateTime occurredAt) {
        this.entryId = entryId;
        this.eventType = eventType;
        this.boardId = boardId;
        this.executedBy = executedBy;
        this.description = description;
        this.occurredAt = occurredAt;
    }

    public String getEntryId() {
        return entryId;
    }

    public void setEntryId(String entryId) {
        this.entryId = entryId;
    }

    public String getEventType() {
        return eventType;
    }

    public void setEventType(String eventType) {
        this.eventType = eventType;
    }

    public String getBoardId() {
        return boardId;
    }

    public void setBoardId(String boardId) {
        this.boardId = boardId;
    }

    public String getExecutedBy() {
        return executedBy;
    }

    public void setExecutedBy(String executedBy) {
        this.executedBy = executedBy;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public LocalDateTime getOccurredAt() {
        return occurredAt;
    }

    public void setOccurredAt(LocalDateTime o) {
        this.occurredAt = o;
    }
}

package es.umu.fium.pds.flowboard.client.model.Entities;

public record HistoryEntry(
        String entryId,
        String eventType,
        String boardId,
        String executedById,
        String executedByEmail,
        String executedByName,
        String description,
        String occurredAt
) {
}
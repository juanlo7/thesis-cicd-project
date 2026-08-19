package es.umu.fium.pds.flowboard.adapters.rest.dto.response.history;

public record HistoryEntryResponseDTO(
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
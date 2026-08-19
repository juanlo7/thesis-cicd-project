package es.umu.fium.pds.flowboard.client.model.Entities;

import java.util.List;

public record HistoryPageResponse(
        List<HistoryEntry> items,
        int page,
        int size,
        long totalElements,
        int totalPages,
        String sort
) {
}

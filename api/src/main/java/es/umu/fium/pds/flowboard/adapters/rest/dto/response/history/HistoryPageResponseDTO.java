package es.umu.fium.pds.flowboard.adapters.rest.dto.response.history;

import java.util.List;

public record HistoryPageResponseDTO(
        List<HistoryEntryResponseDTO> items,
        int page,
        int size,
        long totalElements,
        int totalPages,
        String sort
) {
}

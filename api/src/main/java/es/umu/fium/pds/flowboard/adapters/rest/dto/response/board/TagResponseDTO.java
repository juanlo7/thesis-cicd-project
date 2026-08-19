package es.umu.fium.pds.flowboard.adapters.rest.dto.response.board;

public record TagResponseDTO(
        String id,
        String name,
        String colorHex
) {
}
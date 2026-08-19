package es.umu.fium.pds.flowboard.adapters.rest.dto.response.board;

public record CheckItemResponseDTO(
        String id,
        String name,
        boolean checked
) {
}
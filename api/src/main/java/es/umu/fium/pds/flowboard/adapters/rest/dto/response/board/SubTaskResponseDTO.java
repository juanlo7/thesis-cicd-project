package es.umu.fium.pds.flowboard.adapters.rest.dto.response.board;

public record SubTaskResponseDTO(
        String id,
        String name,
        String description,
        boolean completed
) {
}
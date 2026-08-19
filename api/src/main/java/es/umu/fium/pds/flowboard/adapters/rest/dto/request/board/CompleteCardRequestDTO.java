package es.umu.fium.pds.flowboard.adapters.rest.dto.request.board;

import io.swagger.v3.oas.annotations.media.Schema;

public record CompleteCardRequestDTO(
        @Schema(example = "550e8400-e29b-41d4-a716-446655440010") String sourceListId
) {
}
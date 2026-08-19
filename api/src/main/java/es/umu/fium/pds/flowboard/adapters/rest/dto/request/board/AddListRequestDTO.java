package es.umu.fium.pds.flowboard.adapters.rest.dto.request.board;

import io.swagger.v3.oas.annotations.media.Schema;

public record AddListRequestDTO(
        @Schema(example = "En progreso") String name,
        @Schema(example = "100") Long maxSize
) {
}
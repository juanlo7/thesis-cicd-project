package es.umu.fium.pds.flowboard.adapters.rest.dto.request.board;

import io.swagger.v3.oas.annotations.media.Schema;

public record AddTagRequestDTO(
        @Schema(example = "backend") String name,
        @Schema(example = "#1F8A70") String colorHex
) {
}
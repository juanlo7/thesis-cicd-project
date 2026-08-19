package es.umu.fium.pds.flowboard.adapters.rest.dto.request.board;

import io.swagger.v3.oas.annotations.media.Schema;

public record RenameTagRequestDTO(
        @Schema(example = "backend-core") String name
) {
}
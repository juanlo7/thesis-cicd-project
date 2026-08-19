package es.umu.fium.pds.flowboard.adapters.rest.dto.request.board;

import io.swagger.v3.oas.annotations.media.Schema;

public record RenameListRequestDTO(
        @Schema(example = "Review") String name
) {
}
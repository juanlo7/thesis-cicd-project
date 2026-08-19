package es.umu.fium.pds.flowboard.adapters.rest.dto.request.board;

import io.swagger.v3.oas.annotations.media.Schema;

public record RenameBoardRequestDTO(
        @Schema(example = "Proyecto PDS - Sprint 2") String name
) {
}
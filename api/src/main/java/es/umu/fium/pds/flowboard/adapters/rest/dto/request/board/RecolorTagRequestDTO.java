package es.umu.fium.pds.flowboard.adapters.rest.dto.request.board;

import io.swagger.v3.oas.annotations.media.Schema;

public record RecolorTagRequestDTO(
        @Schema(example = "#3A86FF") String colorHex
) {
}
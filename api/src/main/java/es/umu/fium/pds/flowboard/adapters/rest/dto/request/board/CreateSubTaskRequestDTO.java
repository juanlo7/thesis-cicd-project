package es.umu.fium.pds.flowboard.adapters.rest.dto.request.board;

import io.swagger.v3.oas.annotations.media.Schema;

public record CreateSubTaskRequestDTO(
        @Schema(example = "Diseñar endpoint") String name,
        @Schema(example = "Definir ruta y payload") String description
) {
}
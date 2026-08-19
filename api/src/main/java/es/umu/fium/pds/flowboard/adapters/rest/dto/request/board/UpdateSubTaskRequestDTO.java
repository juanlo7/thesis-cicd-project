package es.umu.fium.pds.flowboard.adapters.rest.dto.request.board;

import io.swagger.v3.oas.annotations.media.Schema;

public record UpdateSubTaskRequestDTO(
        @Schema(example = "Diseñar modal de detalles") String name,
        @Schema(example = "Usar estilos homogéneos y validar UX") String description
) {
}

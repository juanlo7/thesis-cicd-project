package es.umu.fium.pds.flowboard.adapters.rest.dto.request.board;

import io.swagger.v3.oas.annotations.media.Schema;

public record UpdateCardRequestDTO(
        @Schema(example = "Implementar BoardEndpoint v2") String name,
        @Schema(example = "Actualizar endpoint y documentar swagger") String description
) {
}
package es.umu.fium.pds.flowboard.adapters.rest.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public record JoinBoardRequest(
        @Schema(description = "Código (UUID) del tablero al que unirse")
        String code
) {}
package es.umu.fium.pds.flowboard.adapters.rest.dto.request.auth;

import io.swagger.v3.oas.annotations.media.Schema;

public record RegisterRequest(
        @Schema(example = "Juan Perez") String userName,
        @Schema(example = "juan.perez@example.com") String email,
        @Schema(example = "Password123!") String password
) {
}

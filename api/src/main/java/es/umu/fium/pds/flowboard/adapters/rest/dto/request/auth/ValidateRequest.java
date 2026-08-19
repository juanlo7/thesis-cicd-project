package es.umu.fium.pds.flowboard.adapters.rest.dto.request.auth;

import io.swagger.v3.oas.annotations.media.Schema;

public record ValidateRequest(
        @Schema(example = "123456") String code,
        @Schema(example = "juan.perez@example.com") String email
) {
}

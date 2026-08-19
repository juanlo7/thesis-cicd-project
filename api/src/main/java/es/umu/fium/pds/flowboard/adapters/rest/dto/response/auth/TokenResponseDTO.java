package es.umu.fium.pds.flowboard.adapters.rest.dto.response.auth;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

public record TokenResponseDTO(
        @Schema(example = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...")
        @JsonProperty("access_token")
        String accessToken,
        
        @Schema(example = "def50200a...")
        @JsonProperty("refresh_token")
        String refreshToken,
        
        @Schema(example = "Credenciales inválidas")
        @JsonProperty("error message")
        String errorMessage
) {
}

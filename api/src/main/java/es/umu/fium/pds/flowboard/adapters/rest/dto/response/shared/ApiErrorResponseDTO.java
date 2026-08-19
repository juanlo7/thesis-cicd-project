package es.umu.fium.pds.flowboard.adapters.rest.dto.response.shared;

public record ApiErrorResponseDTO(
        String timestamp,
        int status,
        String error,
        String message,
        String path
) {
}

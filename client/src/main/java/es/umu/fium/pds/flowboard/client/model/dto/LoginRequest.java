package es.umu.fium.pds.flowboard.client.model.dto;

public record LoginRequest(
        String email,
        String password
) {
}

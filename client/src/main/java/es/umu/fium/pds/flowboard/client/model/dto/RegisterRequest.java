package es.umu.fium.pds.flowboard.client.model.dto;

public record RegisterRequest(
        String userName,
        String email,
        String password
) {
}
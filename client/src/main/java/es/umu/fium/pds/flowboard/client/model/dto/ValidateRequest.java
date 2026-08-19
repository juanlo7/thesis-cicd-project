package es.umu.fium.pds.flowboard.client.model.dto;

public record ValidateRequest(
        String code,
        String email
) {
}
package es.umu.fium.pds.flowboard.client.model.dto;

public record UpdateCardRequest(
        String name,
        String description
) {
}
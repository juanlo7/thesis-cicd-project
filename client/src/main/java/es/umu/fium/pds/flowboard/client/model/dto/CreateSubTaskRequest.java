package es.umu.fium.pds.flowboard.client.model.dto;

public record CreateSubTaskRequest(
        String name,
        String description
) {
}
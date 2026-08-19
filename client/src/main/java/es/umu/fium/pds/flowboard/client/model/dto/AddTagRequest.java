package es.umu.fium.pds.flowboard.client.model.dto;

public record AddTagRequest(
        String name,
        String colorHex
) {
}
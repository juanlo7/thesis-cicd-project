package es.umu.fium.pds.flowboard.client.model.dto;

public record AddListRequest(
        String name,
        Long maxSize
) {
}
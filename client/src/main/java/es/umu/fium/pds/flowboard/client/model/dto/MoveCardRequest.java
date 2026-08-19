package es.umu.fium.pds.flowboard.client.model.dto;

public record MoveCardRequest(
        String sourceListId,
        String targetListId
) {
}
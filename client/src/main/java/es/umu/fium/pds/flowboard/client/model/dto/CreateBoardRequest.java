package es.umu.fium.pds.flowboard.client.model.dto;

public record CreateBoardRequest(
        String name,
        String finishedListTitle,
        String defaultListTitle,
        Long finishedListMaxSize,
        Long defaultListMaxSize
) {
}

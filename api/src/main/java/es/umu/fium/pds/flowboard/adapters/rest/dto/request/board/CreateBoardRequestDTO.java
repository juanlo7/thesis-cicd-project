package es.umu.fium.pds.flowboard.adapters.rest.dto.request.board;

import io.swagger.v3.oas.annotations.media.Schema;

public record CreateBoardRequestDTO(
        @Schema(example = "Proyecto PDS") String name,
        @Schema(example = "Done") String finishedListTitle,
        @Schema(example = "To Do") String defaultListTitle,
        @Schema(example = "20") Long finishedListMaxSize,
        @Schema(example = "50") Long defaultListMaxSize
) {
}

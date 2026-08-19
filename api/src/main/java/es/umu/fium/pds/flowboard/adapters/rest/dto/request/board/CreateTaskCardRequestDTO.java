package es.umu.fium.pds.flowboard.adapters.rest.dto.request.board;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

public record CreateTaskCardRequestDTO(
        @Schema(example = "Implementar BoardEndpoint") String name,
        @Schema(example = "Crear endpoint REST con OpenAPI") String description,
        List<CreateSubTaskRequestDTO> subTasks,
        List<String> tagIds
) {
}
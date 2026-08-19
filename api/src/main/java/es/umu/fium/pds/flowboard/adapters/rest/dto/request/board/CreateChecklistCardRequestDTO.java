package es.umu.fium.pds.flowboard.adapters.rest.dto.request.board;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

public record CreateChecklistCardRequestDTO(
        @Schema(example = "Checklist de despliegue") String name,
        @Schema(example = "Antes de pasar a producción") String description,
        List<String> checkItems,
        List<String> tagIds
) {
}
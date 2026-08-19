package es.umu.fium.pds.flowboard.adapters.rest.dto.response.board;

import java.util.List;

public record CardResponseDTO(
        String id,
        String type,
        String name,
        String description,
        boolean completed,
        List<String> tagIds,
        List<SubTaskResponseDTO> subTasks,
        List<CheckItemResponseDTO> checkItems
) {
}
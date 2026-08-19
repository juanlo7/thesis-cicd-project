package es.umu.fium.pds.flowboard.client.model.dto;

import java.util.List;

public record CreateTaskCardRequest(
        String name,
        String description,
        List<CreateSubTaskRequest> subTasks,
        List<String> tagIds
) {
}
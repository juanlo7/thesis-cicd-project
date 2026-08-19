package es.umu.fium.pds.flowboard.client.model.Entities;

import java.util.List;

public record Card(
        String id,
        String type,
        String name,
        String description,
        boolean completed,
        List<String> tagIds,
        List<SubTask> subTasks,
        List<CheckItem> checkItems
) {
}

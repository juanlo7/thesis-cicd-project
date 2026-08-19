package es.umu.fium.pds.flowboard.client.model.dto;

import java.util.List;

public record CreateChecklistCardRequest(
        String name,
        String description,
        List<String> checkItems,
        List<String> tagIds
) {
}
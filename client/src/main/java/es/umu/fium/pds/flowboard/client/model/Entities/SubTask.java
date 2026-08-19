package es.umu.fium.pds.flowboard.client.model.Entities;

public record SubTask(
        String id,
        String name,
        String description,
        boolean completed
) {
}

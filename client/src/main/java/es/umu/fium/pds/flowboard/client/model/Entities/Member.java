package es.umu.fium.pds.flowboard.client.model.Entities;

public record Member(
        String userId,
        String name,
        String email,
        String role
) {
}

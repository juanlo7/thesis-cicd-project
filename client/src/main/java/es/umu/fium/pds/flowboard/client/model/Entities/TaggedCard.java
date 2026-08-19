package es.umu.fium.pds.flowboard.client.model.Entities;

public record TaggedCard(
        String listId,
        String listTitle,
        Card card
) {
}

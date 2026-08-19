package es.umu.fium.pds.flowboard.client.model.Entities;

import java.util.List;

public record CardList(
        String id,
        String title,
        Long maxSize,
        boolean undroppable,
        List<Card> cards
) {
}

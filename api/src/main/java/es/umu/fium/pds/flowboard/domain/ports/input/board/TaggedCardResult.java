package es.umu.fium.pds.flowboard.domain.ports.input.board;

import es.umu.fium.pds.flowboard.domain.model.board.card.Card;

public record TaggedCardResult(
        String listId,
        String listTitle,
        Card card
) {
}

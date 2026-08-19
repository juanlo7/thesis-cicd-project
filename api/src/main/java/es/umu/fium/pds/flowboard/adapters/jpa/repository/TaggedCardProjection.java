package es.umu.fium.pds.flowboard.adapters.jpa.repository;

import es.umu.fium.pds.flowboard.adapters.jpa.entity.board.card.CardEntity;

public record TaggedCardProjection(
        String listId,
        String listTitle,
        CardEntity card
) {}

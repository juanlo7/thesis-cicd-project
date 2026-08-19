package es.umu.fium.pds.flowboard.client.model.Entities;

import java.util.List;

public record Board(
        String id,
        String name,
        String state,
        String ownerId,
        List<Member> members,
        List<CardList> lists,
        List<Tag> tags
) {
}

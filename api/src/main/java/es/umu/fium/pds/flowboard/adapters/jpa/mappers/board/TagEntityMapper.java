package es.umu.fium.pds.flowboard.adapters.jpa.mappers.board;

import es.umu.fium.pds.flowboard.adapters.jpa.entity.board.tag.TagEntity;
import es.umu.fium.pds.flowboard.adapters.jpa.entity.board.BoardEntity;
import es.umu.fium.pds.flowboard.domain.model.board.tag.Tag;
import es.umu.fium.pds.flowboard.domain.model.board.tag.TagId;
import org.springframework.stereotype.Component;

@Component
public class TagEntityMapper {

    public Tag toDomain(TagEntity entity) {
        return new Tag(TagId.of(entity.getId()), entity.getName(), es.umu.fium.pds.flowboard.domain.model.board.tag.HexColor.of(entity.getColorHex()));
    }

    public TagEntity toEntity(Tag tag, BoardEntity boardEntity) {
        return new TagEntity(
                tag.id().value(),
                tag.name(),
                tag.colorHex().value(),
                boardEntity
        );
    }
}
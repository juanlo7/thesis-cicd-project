package es.umu.fium.pds.flowboard.adapters.jpa.mappers.board;

import es.umu.fium.pds.flowboard.adapters.jpa.entity.board.card.CheckItemEntity;
import es.umu.fium.pds.flowboard.domain.model.board.card.CheckItem;
import es.umu.fium.pds.flowboard.domain.model.board.card.CheckItemId;
import org.springframework.stereotype.Component;

@Component
public class CheckItemEntityMapper {
    public CheckItem toDomain(CheckItemEntity entity) {
        CheckItem item = new CheckItem(
                CheckItemId.of(entity.getId()),
                entity.getName()
        );
        if (entity.isChecked()) item.check();
        return item;
    }

    public CheckItemEntity toEntity(CheckItem item) {
        return new CheckItemEntity(
                item.getId().value(),
                item.getName(),
                item.isChecked()
        );
    }
}
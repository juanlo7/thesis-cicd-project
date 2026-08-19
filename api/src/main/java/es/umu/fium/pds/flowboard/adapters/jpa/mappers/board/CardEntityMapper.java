package es.umu.fium.pds.flowboard.adapters.jpa.mappers.board;

import es.umu.fium.pds.flowboard.adapters.jpa.entity.board.card.*;
import es.umu.fium.pds.flowboard.adapters.jpa.entity.board.cardlist.CardListEntity;
import es.umu.fium.pds.flowboard.domain.model.board.card.*;
import es.umu.fium.pds.flowboard.domain.model.board.tag.TagId;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class CardEntityMapper {
    private final SubTaskEntityMapper subTaskEntityMapper;
    private final CheckItemEntityMapper checkItemEntityMapper;

    public CardEntityMapper(SubTaskEntityMapper subTaskEntityMapper, CheckItemEntityMapper checkItemEntityMapper) {
        this.subTaskEntityMapper = subTaskEntityMapper;
        this.checkItemEntityMapper = checkItemEntityMapper;
    }

    public Card toDomain(CardEntity entity) {
        List<TagId> tags = entity.getTagIds().stream()
                .map(TagId::of)
                .toList();
        if (entity instanceof CardTaskEntity taskEntity) {
            List<SubTask> subTasks = taskEntity.getSubTasks().stream()
                    .map(subTaskEntityMapper::toDomain)
                    .toList();
            return CardTask.reconstitute(
                    CardId.of(entity.getId()),
                    entity.getName(),
                    entity.getDescription(),
                    entity.isCompleted(),
                    tags,
                    subTasks
            );
        } else if (entity instanceof CardChecklistEntity checklistEntity) {
            List<CheckItem> checkItems = checklistEntity.getCheckItems().stream()
                    .map(checkItemEntityMapper::toDomain)
                    .toList();
            return CardChecklist.reconstitute(
                    CardId.of(entity.getId()),
                    entity.getName(),
                    entity.getDescription(),
                    entity.isCompleted(),
                    tags,
                    checkItems
            );
        }
        throw new IllegalStateException("Tipo de tarjeta desconocido: " + entity.getClass().getSimpleName());
    }

    public CardEntity toEntity(Card card, CardListEntity cardListEntity) {
        List<String> tagIds = card.getTags().stream()
                .map(tagId -> tagId.value())
                .toList();
        if (card instanceof CardTask task) {
            CardTaskEntity entity = new CardTaskEntity(
                    task.getId().value(),
                    task.getName(),
                    task.getDescription(),
                    task.isCompleted(),
                    cardListEntity,
                    tagIds,
                    new ArrayList<>()
            );
            List<SubTaskEntity> subTasks = task.getSubTasks().stream()
                    .map(subTaskEntityMapper::toEntity)
                    .toList();
            entity.setSubTasks(new ArrayList<>(subTasks));
            return entity;
        } else if (card instanceof CardChecklist checklist) {
            CardChecklistEntity entity = new CardChecklistEntity(
                    checklist.getId().value(),
                    checklist.getName(),
                    checklist.getDescription(),
                    checklist.isCompleted(),
                    cardListEntity,
                    tagIds,
                    new ArrayList<>()
            );
            List<CheckItemEntity> checkItems = checklist.getCheckItems().stream()
                    .map(checkItemEntityMapper::toEntity)
                    .toList();
            entity.setCheckItems(new ArrayList<>(checkItems));
            return entity;
        }
        throw new IllegalStateException("Tipo de tarjeta desconocido: " + card.getClass().getSimpleName());
    }
}
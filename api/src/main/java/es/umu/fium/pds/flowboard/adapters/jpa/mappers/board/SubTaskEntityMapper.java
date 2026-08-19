package es.umu.fium.pds.flowboard.adapters.jpa.mappers.board;
import es.umu.fium.pds.flowboard.adapters.jpa.entity.board.card.SubTaskEntity;
import es.umu.fium.pds.flowboard.domain.model.board.card.SubTask;
import es.umu.fium.pds.flowboard.domain.model.board.card.SubTaskId;
import org.springframework.stereotype.Component;
@Component
public class SubTaskEntityMapper {
    public SubTask toDomain(SubTaskEntity entity) {
        SubTask subTask = new SubTask(
                SubTaskId.of(entity.getId()),
                entity.getName(),
                entity.getDescription()
        );
        if (entity.isCompleted()) subTask.complete();
        return subTask;
    }
    public SubTaskEntity toEntity(SubTask subTask) {
        return new SubTaskEntity(
                subTask.getId().value(),
                subTask.getName(),
                subTask.getDescription(),
                subTask.isCompleted()
        );
    }
}
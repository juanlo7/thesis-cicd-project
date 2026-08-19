package es.umu.fium.pds.flowboard.adapters.rest.mappers.board;

import es.umu.fium.pds.flowboard.adapters.rest.dto.response.board.CardResponseDTO;
import es.umu.fium.pds.flowboard.adapters.rest.dto.response.board.CheckItemResponseDTO;
import es.umu.fium.pds.flowboard.adapters.rest.dto.response.board.SubTaskResponseDTO;
import es.umu.fium.pds.flowboard.domain.model.board.card.Card;
import es.umu.fium.pds.flowboard.domain.model.board.card.CardChecklist;
import es.umu.fium.pds.flowboard.domain.model.board.card.CardTask;
import es.umu.fium.pds.flowboard.domain.model.board.tag.TagId;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class CardRestMapper {
    public CardResponseDTO toResponse(Card card) {
        String type = (card instanceof CardTask) ? "TASK" : "CHECKLIST";
        List<String> tagIds = card.getTags().stream().map(TagId::value).toList();
        List<SubTaskResponseDTO> subTasks = List.of();
        if (card instanceof CardTask task) {
            subTasks = task.getSubTasks().stream()
                    .map(s -> new SubTaskResponseDTO(
                            s.getId().value(),
                            s.getName(),
                            s.getDescription(),
                            s.isCompleted()
                    ))
                    .toList();
        }
        List<CheckItemResponseDTO> checkItems = List.of();
        if (card instanceof CardChecklist checklist) {
            checkItems = checklist.getCheckItems().stream()
                    .map(i -> new CheckItemResponseDTO(
                            i.getId().value(),
                            i.getName(),
                            i.isChecked()
                    ))
                    .toList();
        }
        return new CardResponseDTO(
                card.getId().value(),
                type,
                card.getName(),
                card.getDescription(),
                card.isCompleted(),
                tagIds,
                subTasks,
                checkItems
        );
    }
}
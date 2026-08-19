package es.umu.fium.pds.flowboard.domain.ports.input.board.commands;

import es.umu.fium.pds.flowboard.domain.model.board.BoardId;
import es.umu.fium.pds.flowboard.domain.model.board.card.CardId;
import es.umu.fium.pds.flowboard.domain.model.board.card.SubTaskId;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;

public record UpdateSubTaskCommand(
        BoardId boardId,
        CardId cardId,
        SubTaskId subTaskId,
        String newName,
        String newDescription,
        UserId executedBy
) {
}

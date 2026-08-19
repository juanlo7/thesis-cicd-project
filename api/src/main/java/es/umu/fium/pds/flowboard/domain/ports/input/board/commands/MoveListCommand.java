package es.umu.fium.pds.flowboard.domain.ports.input.board.commands;

import es.umu.fium.pds.flowboard.domain.model.board.BoardId;
import es.umu.fium.pds.flowboard.domain.model.board.cardlist.CardListId;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;

public record MoveListCommand(
        BoardId boardId,
        CardListId listId,
        int targetIndex,
        UserId executedBy
) {
}
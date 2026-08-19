package es.umu.fium.pds.flowboard.domain.ports.input.board.commands;

import es.umu.fium.pds.flowboard.domain.model.board.BoardId;
import es.umu.fium.pds.flowboard.domain.model.board.card.CardId;
import es.umu.fium.pds.flowboard.domain.model.board.card.CheckItemId;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;

public record RemoveCheckItemCommand(
        BoardId boardId,
        CardId cardId,
        CheckItemId checkItemId,
        UserId executedBy
) {
}
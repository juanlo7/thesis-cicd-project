package es.umu.fium.pds.flowboard.domain.ports.input.board.commands;

import es.umu.fium.pds.flowboard.domain.model.board.BoardId;
import es.umu.fium.pds.flowboard.domain.model.board.card.CardId;
import es.umu.fium.pds.flowboard.domain.model.board.card.CheckItem;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;

public record AddCheckItemCommand(
        BoardId boardId,
        CardId cardId,
        CheckItem checkItem,
        UserId executedBy
) {
}
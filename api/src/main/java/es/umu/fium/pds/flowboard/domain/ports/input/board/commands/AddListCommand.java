package es.umu.fium.pds.flowboard.domain.ports.input.board.commands;

import es.umu.fium.pds.flowboard.domain.model.board.BoardId;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;

public record AddListCommand(
        BoardId boardId,
        String listName,
        Long maxSize,
        UserId executedBy
) {}

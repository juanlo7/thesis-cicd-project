package es.umu.fium.pds.flowboard.domain.ports.input.board.commands;

import es.umu.fium.pds.flowboard.domain.model.user.Email;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;

public record CreateBoardCommand(
        String name,
        UserId executedBy,
        Email ownerEmail,
        String finishedListTitle,
        String defaultListTitle,
        Long finishedListMaxSize,
        Long defaultListMaxSize
) {}

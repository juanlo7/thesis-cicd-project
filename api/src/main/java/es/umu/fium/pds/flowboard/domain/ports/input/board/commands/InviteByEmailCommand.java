package es.umu.fium.pds.flowboard.domain.ports.input.board.commands;

import es.umu.fium.pds.flowboard.domain.model.board.BoardId;
import es.umu.fium.pds.flowboard.domain.model.user.Email;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;

public record InviteByEmailCommand(
        BoardId boardId,
        Email targetEmail,
        UserId executedBy,
        String inviterName
) {}

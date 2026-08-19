package es.umu.fium.pds.flowboard.domain.exceptions;

import es.umu.fium.pds.flowboard.domain.model.board.BoardId;

public class BoardLockedException extends RuntimeException {

    private static final String MESSAGE = "El tablero '%s' está bloqueado y no permite esta operación";

    public BoardLockedException(String boardId) {
        super(String.format(MESSAGE, boardId));
    }

    public BoardLockedException(BoardId boardId) {
        super(String.format(MESSAGE, boardId.value()));
    }

    public BoardLockedException(String boardId, Exception e) {
        super(String.format(MESSAGE, boardId), e);
    }

    public BoardLockedException(BoardId boardId, Exception e) {
        super(String.format(MESSAGE, boardId.value()), e);
    }
}
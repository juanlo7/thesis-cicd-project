package es.umu.fium.pds.flowboard.domain.exceptions;

import es.umu.fium.pds.flowboard.domain.model.board.BoardId;

public class BoardNotFoundException extends RuntimeException {
    private static final String MESSAGE = "El tablero '%s' no existe";

    public BoardNotFoundException(BoardId boardId) {
        super(String.format(MESSAGE, boardId.value()));
    }

    public BoardNotFoundException(String boardId) {
        super(String.format(MESSAGE, boardId));
    }
}
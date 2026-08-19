package es.umu.fium.pds.flowboard.domain.exceptions;

import es.umu.fium.pds.flowboard.domain.model.board.tag.TagId;

public class TagNotFoundException extends RuntimeException {

    private static final String MESSAGE =
            "El tag '%s' no existe en este tablero";

    public TagNotFoundException(String tagId) {
        super(String.format(MESSAGE, tagId));
    }

    public TagNotFoundException(TagId tagId) {
        super(String.format(MESSAGE, tagId.value()));
    }

    public TagNotFoundException(String tagId, Exception e) {
        super(String.format(MESSAGE, tagId), e);
    }

    public TagNotFoundException(TagId tagId, Exception e) {
        super(String.format(MESSAGE, tagId.value()), e);
    }
}
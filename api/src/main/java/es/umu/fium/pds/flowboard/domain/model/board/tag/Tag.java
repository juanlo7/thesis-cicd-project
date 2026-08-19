package es.umu.fium.pds.flowboard.domain.model.board.tag;

import java.util.Objects;

public record Tag(TagId id, String name, HexColor colorHex) {

    private static final String ID_NULL       = "TagId no puede ser null";
    private static final String NAME_NULL     = "El nombre del tag no puede ser null";
    private static final String NAME_BLANK    = "El nombre del tag no puede estar vacío";
    private static final String COLOR_NULL    = "El color del tag no puede ser null";

    public Tag {
        Objects.requireNonNull(id,       ID_NULL);
        Objects.requireNonNull(name,     NAME_NULL);
        Objects.requireNonNull(colorHex, COLOR_NULL);
        if (name.isBlank())
            throw new IllegalArgumentException(NAME_BLANK);
    }

    public static Tag create(String name, String colorHex) {
        return new Tag(TagId.generate(), name, HexColor.of(colorHex));
    }
}
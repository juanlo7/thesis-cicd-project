package es.umu.fium.pds.flowboard.domain.model.board.tag;

import java.util.Objects;

public record HexColor(String value) {
    private static final String COLOR_NULL    = "El color no puede ser null";
    private static final String COLOR_INVALID = "El color no tiene formato válido (#RRGGBB): ";

    public HexColor {
        Objects.requireNonNull(value, COLOR_NULL);
        if (!value.matches("#[0-9A-Fa-f]{6}")) {
            throw new IllegalArgumentException(COLOR_INVALID + value);
        }
    }

    public static HexColor of(String value) {
        return new HexColor(value);
    }
}

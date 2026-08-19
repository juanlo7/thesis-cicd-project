package es.umu.fium.pds.flowboard.domain.model.board.card;

import java.util.Objects;

//Un item de checklist pertenece exclusivamente a una CardChecklist.
public class CheckItem {

    private static final String ID_NULL      = "CheckItemId no puede ser null";
    private static final String NOMBRE_NULL  = "El nombre no puede ser null";
    private static final String NOMBRE_BLANK = "El nombre no puede estar vacío";

    private final CheckItemId id;
    private String name;
    private boolean checked;

    public CheckItem(CheckItemId id, String name) {
        Objects.requireNonNull(id,   ID_NULL);
        Objects.requireNonNull(name, NOMBRE_NULL);
        if (name.isBlank()) throw new IllegalArgumentException(NOMBRE_BLANK);

        this.id      = id;
        this.name    = name;
        this.checked = false;
    }

    public void check() {
        this.checked = true;
    }

    public void uncheck() {
        this.checked = false;
    }

    public void setName(String name) {
        Objects.requireNonNull(name, NOMBRE_NULL);
        if (name.isBlank()) throw new IllegalArgumentException(NOMBRE_BLANK);
        this.name = name;
    }

    public CheckItemId getId() { return id; }
    public String getName()    { return name; }
    public boolean isChecked() { return checked; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CheckItem other)) return false;
        return Objects.equals(id, other.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
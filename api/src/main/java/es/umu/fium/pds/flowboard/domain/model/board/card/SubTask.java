package es.umu.fium.pds.flowboard.domain.model.board.card;

import java.util.Objects;

//Una subtarea pertenece exclusivamente a una CardTask.
public class SubTask {

    private static final String ID_NULL      = "SubTaskId no puede ser null";
    private static final String NOMBRE_NULL  = "El nombre no puede ser null";
    private static final String NOMBRE_BLANK = "El nombre no puede estar vacío";
    private static final String DESC_NULL    = "La descripción no puede ser null";

    private final SubTaskId id;
    private String name;
    private String description;
    private boolean completed;

    public SubTask(SubTaskId id, String name, String description) {
        Objects.requireNonNull(id,          ID_NULL);
        Objects.requireNonNull(name,        NOMBRE_NULL);
        Objects.requireNonNull(description, DESC_NULL);
        if (name.isBlank()) throw new IllegalArgumentException(NOMBRE_BLANK);

        this.id          = id;
        this.name        = name;
        this.description = description;
        this.completed   = false;
    }

    public void complete() {
        this.completed = true;
    }

    public void decomplete() {
        this.completed = false;
    }

    public void setName(String name) {
        Objects.requireNonNull(name, NOMBRE_NULL);
        if (name.isBlank()) throw new IllegalArgumentException(NOMBRE_BLANK);
        this.name = name;
    }

    public void setDescription(String description) {
        Objects.requireNonNull(description, DESC_NULL);
        this.description = description;
    }

    public SubTaskId getId()       { return id; }
    public String getName()        { return name; }
    public String getDescription() { return description; }
    public boolean isCompleted()   { return completed; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof SubTask other)) return false;
        return Objects.equals(id, other.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
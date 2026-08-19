package es.umu.fium.pds.flowboard.domain.model.board.card;

import es.umu.fium.pds.flowboard.domain.model.board.tag.TagId;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

// Invariantes:
//  - Una tarjeta completada no puede volver a completarse.
//  - No puede haber dos tags iguales en la misma tarjeta.
//  - El nombre no puede ser null ni vacío.
public abstract class Card {

    private static final String CARDID_NULL     = "CardId no puede ser null";
    private static final String NOMBRE_NULL     = "El nombre no puede ser null";
    private static final String NOMBRE_BLANK    = "El nombre no puede estar vacío";
    private static final String DESC_NULL       = "La descripción no puede ser null";
    private static final String EXECUTEDBY_NULL = "ExecutedBy no puede ser null";
    private static final String TAGID_NULL      = "TagId no puede ser null";
    private static final String ERR_YA_NO_COMPLETADA = "La tarjeta NO está completada";
    private static final String ERR_YA_COMPLETADA = "La tarjeta ya está completada";
    private static final String ERR_TAG_YA_EXISTE = "La tarjeta ya tiene ese tag asignado";
    private static final String ERR_TAG_NO_EXISTE = "La tarjeta no tiene ese tag asignado";

    private final CardId id;
    private String name;
    private String description;
    private boolean completed;
    private final List<TagId> tags;

    protected Card(CardId id, String name, String description) {
        Objects.requireNonNull(id,          CARDID_NULL);
        Objects.requireNonNull(name,        NOMBRE_NULL);
        Objects.requireNonNull(description, DESC_NULL);
        if (name.isBlank()) throw new IllegalArgumentException(NOMBRE_BLANK);

        this.id          = id;
        this.name        = name;
        this.description = description;
        this.completed   = false;
        this.tags        = new ArrayList<>();
    }

    protected Card(CardId id, String name, String description,
                   boolean completed, List<TagId> tags) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.completed = completed;
        this.tags = new ArrayList<>(tags);
    }

    //Métodos para gestionar la tarjeta

    public void rename(String newName, UserId executedBy) {
        Objects.requireNonNull(newName,    NOMBRE_NULL);
        Objects.requireNonNull(executedBy, EXECUTEDBY_NULL);
        if (newName.isBlank()) throw new IllegalArgumentException(NOMBRE_BLANK);

        this.name = newName;
    }

    public void changeDescription(String newDescription, UserId executedBy) {
        Objects.requireNonNull(newDescription, DESC_NULL);
        Objects.requireNonNull(executedBy,     EXECUTEDBY_NULL);

        this.description = newDescription;
    }

    public void complete(UserId executedBy) {
        Objects.requireNonNull(executedBy, EXECUTEDBY_NULL);
        if (this.completed) {
            throw new IllegalStateException(ERR_YA_COMPLETADA);
        }

        this.completed = true;
    }

    public void uncomplete(UserId executedBy) {
        Objects.requireNonNull(executedBy, EXECUTEDBY_NULL);
        if (!this.completed) {
            throw new IllegalStateException(ERR_YA_NO_COMPLETADA);
        }

        this.completed = false;
    }

    public void addTag(TagId tagId, UserId executedBy) {
        Objects.requireNonNull(tagId,      TAGID_NULL);
        Objects.requireNonNull(executedBy, EXECUTEDBY_NULL);

        if (tags.contains(tagId)) {
            throw new IllegalStateException(ERR_TAG_YA_EXISTE);
        }

        tags.add(tagId);
    }

    public void removeTag(TagId tagId, UserId executedBy) {
        Objects.requireNonNull(tagId,      TAGID_NULL);
        Objects.requireNonNull(executedBy, EXECUTEDBY_NULL);

        if (!tags.contains(tagId)) {
            throw new IllegalStateException(ERR_TAG_NO_EXISTE);
        }

        tags.remove(tagId);
    }

    //Getters

    public CardId getId()          { return id; }
    public String getName()        { return name; }
    public String getDescription() { return description; }
    public boolean isCompleted()   { return completed; }

    public List<TagId> getTags() {
        return Collections.unmodifiableList(tags);
    }

    //Equals, hashcode, toString — identidad basada en CardId

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Card other)) return false;
        return Objects.equals(id, other.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "Card{id=" + id + ", name='" + name + "', completed=" + completed + "}";
    }
}
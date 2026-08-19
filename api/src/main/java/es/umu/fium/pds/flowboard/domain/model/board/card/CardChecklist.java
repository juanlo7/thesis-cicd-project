package es.umu.fium.pds.flowboard.domain.model.board.card;

import es.umu.fium.pds.flowboard.domain.model.board.BoardId;
import es.umu.fium.pds.flowboard.domain.model.board.tag.TagId;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

//Aggregate Root: CardChecklist
// - No puede haber dos items con el mismo CheckItemId.
// - No se puede operar sobre un item que no pertenece a esta tarjeta.
public class CardChecklist extends Card {

    private static final String CHECKITEM_NULL   = "CheckItem no puede ser null";
    private static final String CHECKITEMID_NULL = "CheckItemId no puede ser null";
    private static final String EXECUTEDBY_NULL  = "ExecutedBy no puede ser null";

    private static final String ERR_ITEM_YA_EXISTE = "Ya existe un item con ese id";
    private static final String ERR_ITEM_NO_EXISTE = "El item no existe en esta tarjeta";

    private final List<CheckItem> checkItems;

    public CardChecklist(CardId id, BoardId boardId, String name, String description) {
        super(id, name, description);
        this.checkItems = new ArrayList<>();
    }

    public static CardChecklist reconstitute(CardId id, String name, String description,
                                             boolean completed, List<TagId> tags,
                                             List<CheckItem> checkItems) {
        CardChecklist checklist = new CardChecklist(id, name, description, completed, tags);
        checklist.checkItems.addAll(checkItems);
        return checklist;
    }

    private CardChecklist(CardId id, String name, String description,
                          boolean completed, List<TagId> tags) {
        super(id, name, description, completed, tags);
        this.checkItems = new ArrayList<>();
    }

    //Métodos para gestionar CheckItems

    public void addCheckItem(CheckItem checkItem, UserId executedBy) {
        Objects.requireNonNull(checkItem,  CHECKITEM_NULL);
        Objects.requireNonNull(executedBy, EXECUTEDBY_NULL);

        if (checkItems.stream().anyMatch(c -> c.getId().equals(checkItem.getId())))
            throw new IllegalStateException(ERR_ITEM_YA_EXISTE);

        checkItems.add(checkItem);
    }

    public void removeCheckItem(CheckItemId checkItemId, UserId executedBy) {
        Objects.requireNonNull(checkItemId, CHECKITEMID_NULL);
        Objects.requireNonNull(executedBy,  EXECUTEDBY_NULL);

        CheckItem item = findCheckItem(checkItemId);
        checkItems.remove(item);
    }

    public void checkItem(CheckItemId checkItemId, UserId executedBy) {
        Objects.requireNonNull(checkItemId, CHECKITEMID_NULL);
        Objects.requireNonNull(executedBy,  EXECUTEDBY_NULL);

        findCheckItem(checkItemId).check();
    }

    public void uncheckItem(CheckItemId checkItemId, UserId executedBy) {
        Objects.requireNonNull(checkItemId, CHECKITEMID_NULL);
        Objects.requireNonNull(executedBy,  EXECUTEDBY_NULL);

        findCheckItem(checkItemId).uncheck();
    }

    //Getters

    public List<CheckItem> getCheckItems() {
        return Collections.unmodifiableList(checkItems);
    }

    //Métodos privados

    private CheckItem findCheckItem(CheckItemId checkItemId) {
        return checkItems.stream()
                .filter(c -> c.getId().equals(checkItemId))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(ERR_ITEM_NO_EXISTE));
    }
}

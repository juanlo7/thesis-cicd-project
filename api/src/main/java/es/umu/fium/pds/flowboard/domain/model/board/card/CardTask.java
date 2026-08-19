package es.umu.fium.pds.flowboard.domain.model.board.card;

import es.umu.fium.pds.flowboard.domain.model.board.BoardId;
import es.umu.fium.pds.flowboard.domain.model.board.tag.TagId;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

// Aggregate Root: CardTask
//Invariantes:
// - No puede haber dos subtareas con el mismo SubTaskId.
// - No se puede completar una subtarea que no pertenece a esta tarjeta.
public class CardTask extends Card {

    private static final String SUBTASK_NULL = "SubTask no puede ser null";
    private static final String SUBTASKID_NULL = "SubTaskId no puede ser null";
    private static final String EXECUTEDBY_NULL = "ExecutedBy no puede ser null";

    private static final String ERR_SUBTASK_YA_EXISTE = "Ya existe una subtarea con ese id";
    private static final String ERR_SUBTASK_NO_EXISTE = "La subtarea no existe en esta tarjeta";

    private final List<SubTask> subTasks;

    public CardTask(CardId id, BoardId boardId, String name, String description) {
        super(id, name, description);
        this.subTasks = new ArrayList<>();
    }

    public static CardTask reconstitute(CardId id, String name, String description,
                                        boolean completed, List<TagId> tags,
                                        List<SubTask> subTasks) {
        CardTask task = new CardTask(id, name, description, completed, tags);
        task.subTasks.addAll(subTasks);
        return task;
    }

    private CardTask(CardId id, String name, String description,
                     boolean completed, List<TagId> tags) {
        super(id, name, description, completed, tags);
        this.subTasks = new ArrayList<>();
    }

    //Métodos para gestionar SubTasks

    public void addSubTask(SubTask subTask, UserId executedBy) {
        Objects.requireNonNull(subTask, SUBTASK_NULL);
        Objects.requireNonNull(executedBy, EXECUTEDBY_NULL);

        if (subTasks.stream().anyMatch(s -> s.getId().equals(subTask.getId())))
            throw new IllegalStateException(ERR_SUBTASK_YA_EXISTE);

        subTasks.add(subTask);
    }

    public void removeSubTask(SubTaskId subTaskId, UserId executedBy) {
        Objects.requireNonNull(subTaskId, SUBTASKID_NULL);
        Objects.requireNonNull(executedBy, EXECUTEDBY_NULL);

        SubTask subTask = findSubTask(subTaskId);
        subTasks.remove(subTask);
    }

    public void updateSubTask(SubTaskId subTaskId, String newName, String newDescription, UserId executedBy) {
        Objects.requireNonNull(subTaskId, SUBTASKID_NULL);
        Objects.requireNonNull(executedBy, EXECUTEDBY_NULL);

        SubTask subTask = findSubTask(subTaskId);
        subTask.setName(newName);
        subTask.setDescription(newDescription == null ? "" : newDescription);
    }

    public void completeSubTask(SubTaskId subTaskId, UserId executedBy) {
        Objects.requireNonNull(subTaskId, SUBTASKID_NULL);
        Objects.requireNonNull(executedBy, EXECUTEDBY_NULL);

        findSubTask(subTaskId).complete();
    }

    public void uncompleteSubTask(SubTaskId subTaskId, UserId executedBy) {
        Objects.requireNonNull(subTaskId, SUBTASKID_NULL);
        Objects.requireNonNull(executedBy, EXECUTEDBY_NULL);

        findSubTask(subTaskId).decomplete();
    }

    //Getters

    public List<SubTask> getSubTasks() {
        return Collections.unmodifiableList(subTasks);
    }

    //Métodos privados

    private SubTask findSubTask(SubTaskId subTaskId) {
        return subTasks.stream()
                .filter(s -> s.getId().equals(subTaskId))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(ERR_SUBTASK_NO_EXISTE));
    }
}

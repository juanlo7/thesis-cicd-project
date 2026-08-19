package es.umu.fium.pds.flowboard.client.controller.modal;

import es.umu.fium.pds.flowboard.client.model.Entities.*;
import es.umu.fium.pds.flowboard.client.model.service.BoardService;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiFunction;
import java.util.function.Function;

import static es.umu.fium.pds.flowboard.client.controller.utils.AlertUtils.showAlert;

public class ControladorModalDetalleCardFX {

    // Constantes CSS
    private static final String INPUT_STYLE = """
            -fx-background-color: rgba(255,255,255,0.08);
            -fx-text-fill: #ecf0f1;
            -fx-prompt-text-fill: #95a5a6;
            -fx-background-radius: 12;
            -fx-border-color: #3a4a5c;
            -fx-border-radius: 12;
            -fx-padding: 8 10 8 10;
            """;

    private static final String EMPTY_LABEL_STYLE = "-fx-text-fill: #95a5a6; -fx-font-size: 12px;";

    private static final String SUBTASK_TITLE_STYLE = "-fx-text-fill: #ecf0f1; -fx-font-size: 12px; -fx-font-weight: bold;";
    private static final String SUBTASK_DESC_STYLE = "-fx-text-fill: #bdc3c7; -fx-font-size: 11px;";
    private static final String SUBTASK_ROW_STYLE = "-fx-background-color: rgba(255,255,255,0.06); -fx-background-radius: 8; -fx-padding: 7 9;";

    private static final String TYPE_CHIP_STYLE = """
            -fx-text-fill: #f1c40f; -fx-font-size: 10px; -fx-font-weight: bold;
            -fx-background-color: rgba(0,0,0,0.25); -fx-padding: 2 7; -fx-background-radius: 10;
            """;

    private static final String STATUS_CHIP_STYLE = """
            -fx-text-fill: #ecf0f1; -fx-font-size: 10px; -fx-font-weight: bold;
            -fx-background-color: rgba(255,255,255,0.14); -fx-padding: 2 7; -fx-background-radius: 10;
            """;

    private static final String COMPLETE_BTN_STYLE = """
            -fx-background-color: linear-gradient(to right, #6a11cb, #2575fc);
            -fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 14;
            -fx-cursor: hand; -fx-font-size: 10;
            """;

    private static final String EDIT_BTN_STYLE = """
            -fx-background-color: transparent; -fx-border-color: #8ea6c0;
            -fx-border-radius: 12; -fx-text-fill: #dbe7f3; -fx-cursor: hand; -fx-font-size: 10;
            """;

    private static final String REMOVE_BTN_STYLE = """
            -fx-background-color: transparent; -fx-border-color: #e74c3c;
            -fx-border-radius: 12; -fx-text-fill: #e74c3c; -fx-cursor: hand; -fx-font-size: 10;
            """;

    // Interfaces
    @FunctionalInterface
    public interface CardDetailCallback {
        void refreshBoard();
    }

    @FunctionalInterface
    public interface TagsModalOp {
        Optional<List<String>> apply(String title, List<Tag> allTags, List<String> selectedTagIds);
    }

    @FunctionalInterface
    public interface SubTaskModalOp {
        Optional<ControladorModalSubTaskFX.SubTaskModalResult> apply(String title, String initialName, String initialDescription);
    }

    // Enlaces FXML
    @FXML
    private Label lblTitulo;
    @FXML
    private Label lblTipo;
    @FXML
    private Label lblEstado;
    @FXML
    private Label lblDescripcion;
    @FXML
    private HBox rowTags;
    @FXML
    private Button btnGestionarTags;
    @FXML
    private ComboBox<String> cmbMoverDestino;
    @FXML
    private Button btnMover;
    @FXML
    private Button btnCompletar;
    @FXML
    private Label lblItemsTitulo;
    @FXML
    private TextField txtNuevoItem;
    @FXML
    private TextField txtNuevoDetalle;
    @FXML
    private Button btnAddItem;
    @FXML
    private ScrollPane scrollItems;
    @FXML
    private VBox contenedorItems;
    @FXML
    private Button btnEditarGeneral;
    @FXML
    private Button btnEliminar;
    @FXML
    private Button btnCerrar;

    // Estado
    private final BoardService boardService;
    private final String boardId;
    private final String cardId;
    private String sourceListId;
    private final List<CardList> boardLists;
    private final List<Tag> boardTags;
    private final boolean boardLocked;
    private final CardDetailCallback callback;
    private Card currentCard;
    private boolean operationInProgress = false;

    public ControladorModalDetalleCardFX(
            BoardService boardService, String boardId, Card card, CardList sourceList,
            List<CardList> boardLists, List<Tag> boardTags,
            boolean boardLocked, CardDetailCallback callback) {
        this.boardService = boardService;
        this.boardId = boardId;
        this.currentCard = card;
        this.cardId = card.id();
        this.sourceListId = sourceList.id();
        this.boardLists = boardLists == null ? List.of() : boardLists;
        this.boardTags = boardTags == null ? List.of() : boardTags;
        this.boardLocked = boardLocked;
        this.callback = callback;
    }

    @FXML
    public void initialize() {
        ModalStyleUtils.styleComboBox(cmbMoverDestino);
        applyInputTheme();
        styleVerticalScrollPane(scrollItems);
        renderAll();
    }

    // Manejadores de eventos
    @FXML
    void handleCerrar() {
        closeModal();
    }

    @FXML
    void handleEditarGeneral() {
        if (isActionBlocked()) return;

        ControladorModalCardFX.CardModalConfig config = new ControladorModalCardFX.CardModalConfig(
                "Editar tarjeta", currentCard.type(), true, currentCard.name(),
                currentCard.description() == null ? "" : currentCard.description(),
                List.of(), List.of(), List.of(), false, false);

        ViewRouterAccess.showModalCard(config).ifPresent(data ->
                runOperation(
                        boardService.updateCard(boardId, cardId, data.name(), data.description()),
                        "No se pudo editar la tarjeta", false));
    }

    @FXML
    void handleGestionarTags() {
        if (isActionBlocked()) return;

        List<String> currentTags = currentCard.tagIds() == null ? List.of() : currentCard.tagIds();

        ViewRouterAccess.showModalTags("Etiquetas de tarjeta", boardTags, currentTags)
                .ifPresent(selected ->
                        runOperation(syncCardTags(selected), "No se pudieron actualizar etiquetas", false));
    }

    @FXML
    void handleEliminar() {
        if (isActionBlocked()) return;

        if (!ViewRouterAccess.confirm("Eliminar tarjeta", "¿Eliminar tarjeta '" + currentCard.name() + "'?")) {
            return;
        }

        runOperation(boardService.deleteCard(boardId, sourceListId, cardId), "No se pudo eliminar la tarjeta", true);
    }

    @FXML
    void handleCompletar() {
        if (isActionBlocked() || isInDoneList()) return;
        runOperation(boardService.completeCard(boardId, cardId, sourceListId), "No se pudo completar la tarjeta", true);
    }

    @FXML
    void handleMover() {
        if (isActionBlocked()) return;

        CardList target = findTargetListByTitle(cmbMoverDestino.getValue());
        if (target == null) {
            showAlert(Alert.AlertType.INFORMATION, "Mover tarjeta", "Selecciona una lista destino.");
            return;
        }

        runOperation(
                boardService.moveCard(boardId, cardId, sourceListId, target.id()),
                "No se pudo mover la tarjeta. Revisa que la lista destino sea válida.", true);
    }

    @FXML
    void handleAddItem() {
        if (isActionBlocked()) return;

        String name = getTrimmedText(txtNuevoItem);
        if (name.isBlank()) return;

        if (isTaskType()) {
            String detail = getTrimmedText(txtNuevoDetalle);
            runOperation(boardService.addSubTask(boardId, cardId, name, detail), "No se pudo añadir subtarea", false);
        } else {
            runOperation(boardService.addCheckItem(boardId, cardId, name), "No se pudo añadir check", false);
        }
    }

    // Acciones de subtareas y checks
    private void toggleSubTask(SubTask subTask, boolean complete) {
        if (isActionBlocked()) return;

        CompletableFuture<Board> action = complete
                ? boardService.completeSubTask(boardId, cardId, subTask.id())
                : boardService.uncompleteSubTask(boardId, cardId, subTask.id());

        runOperation(action, "No se pudo actualizar subtarea", false);
    }

    private void toggleCheckItem(CheckItem checkItem, boolean checked) {
        if (isActionBlocked()) return;

        CompletableFuture<Board> action = checked
                ? boardService.checkItem(boardId, cardId, checkItem.id())
                : boardService.uncheckItem(boardId, cardId, checkItem.id());

        runOperation(action, "No se pudo actualizar check", false);
    }

    private void removeSubTask(SubTask subTask) {
        if (isActionBlocked()) return;
        runOperation(boardService.removeSubTask(boardId, cardId, subTask.id()), "No se pudo eliminar subtarea", false);
    }

    private void editSubTask(SubTask subTask) {
        if (isActionBlocked()) return;

        String desc = subTask.description() == null ? "" : subTask.description();
        ViewRouterAccess.showModalSubTask("Editar subtarea", subTask.name(), desc)
                .ifPresent(data -> runOperation(
                        boardService.updateSubTask(boardId, cardId, subTask.id(), data.name().trim(), data.description()),
                        "No se pudo actualizar subtarea", false));
    }

    private void removeCheckItem(CheckItem checkItem) {
        if (isActionBlocked()) return;
        runOperation(boardService.removeCheckItem(boardId, cardId, checkItem.id()), "No se pudo eliminar check", false);
    }

    // Operaciones principales
    private void runOperation(CompletableFuture<Board> operation, String friendlyError, boolean closeOnSuccess) {
        operationInProgress = true;

        operation.thenCompose(b -> boardService.getBoardById(boardId))
                .thenAccept(board -> handleOperationSuccess(board, closeOnSuccess))
                .exceptionally(ex -> handleOperationError(ex, friendlyError));
    }

    private void handleOperationSuccess(Board board, boolean closeOnSuccess) {
        Platform.runLater(() -> {
            operationInProgress = false;
            callback.refreshBoard();
            if (closeOnSuccess) {
                closeModal();
            } else {
                refreshFromBoard(board);
            }
        });
    }

    private Void handleOperationError(Throwable ex, String friendlyError) {
        Platform.runLater(() -> {
            operationInProgress = false;
            showAlert(Alert.AlertType.WARNING, "Operación no completada", friendlyCardCapacityError(ex, friendlyError));
        });
        return null;
    }

    private void refreshFromBoard(Board board) {
        if (board == null || board.lists() == null) return;

        for (CardList list : board.lists()) {
            if (list.cards() == null) continue;

            for (Card c : list.cards()) {
                if (Objects.equals(c.id(), cardId)) {
                    currentCard = c;
                    sourceListId = list.id();
                    renderAll();
                    return;
                }
            }
        }
    }

    // Metodos de renderizado
    private void renderAll() {
        renderHeader();
        renderTags();
        renderMoveOptions();
        renderItems();
        applyLockState();

        txtNuevoItem.clear();
        txtNuevoDetalle.clear();
    }

    private void renderHeader() {
        lblTitulo.setText(currentCard.name());
        lblTipo.setText(currentCard.type() == null ? "CARD" : currentCard.type());
        lblEstado.setText(isInDoneList() ? "DONE" : (currentCard.completed() ? "Completada" : "Pendiente"));

        String desc = currentCard.description();
        lblDescripcion.setText((desc == null || desc.isBlank()) ? "(sin descripción)" : desc);

        lblItemsTitulo.setText(isTaskType() ? "Subtareas" : "Checks");

        boolean isTask = isTaskType();
        toggleNodeVisibility(txtNuevoDetalle, isTask);
        txtNuevoItem.setPromptText(isTask ? "Nueva subtarea..." : "Nuevo check...");
    }

    private void renderTags() {
        rowTags.getChildren().clear();

        if (currentCard.tagIds() == null || currentCard.tagIds().isEmpty()) {
            rowTags.getChildren().add(createEmptyLabel("Sin etiquetas"));
            return;
        }

        for (String tagId : currentCard.tagIds()) {
            Tag t = findTag(tagId);
            String text = t == null ? shortId(tagId) : t.name();
            String color = t == null ? "#7f8c8d" : safeColor(t.colorHex());

            Label chip = new Label(text);
            chip.setStyle("-fx-text-fill: " + bestContrastingTextColor(color) + "; -fx-font-size: 11px; -fx-font-weight: bold; " +
                    "-fx-background-color: " + color + "; -fx-padding: 3 8; -fx-background-radius: 10;");
            rowTags.getChildren().add(chip);
        }
    }

    private void renderMoveOptions() {
        List<CardList> destinations = availableMoveTargets();
        List<String> titles = destinations.stream().map(CardList::title).toList();

        cmbMoverDestino.getItems().setAll(titles);
        if (!titles.isEmpty()) {
            cmbMoverDestino.setValue(titles.getFirst());
        }

        toggleNodeVisibility(btnCompletar, !isInDoneList());
    }

    private void renderItems() {
        contenedorItems.getChildren().clear();

        if (isTaskType()) {
            List<SubTask> subs = currentCard.subTasks() == null ? List.of() : currentCard.subTasks();
            if (subs.isEmpty()) {
                contenedorItems.getChildren().add(createEmptyLabel("Sin subtareas"));
                return;
            }
            subs.forEach(st -> contenedorItems.getChildren().add(buildSubTaskRow(st)));
        } else {
            List<CheckItem> checks = currentCard.checkItems() == null ? List.of() : currentCard.checkItems();
            if (checks.isEmpty()) {
                contenedorItems.getChildren().add(createEmptyLabel("Sin checks"));
                return;
            }
            checks.forEach(ci -> contenedorItems.getChildren().add(buildCheckItemRow(ci)));
        }
    }

    private VBox buildSubTaskRow(SubTask subTask) {
        Label title = new Label(subTask.name());
        title.setStyle(SUBTASK_TITLE_STYLE);

        Label typeChip = new Label("SUBTASK");
        typeChip.setStyle(TYPE_CHIP_STYLE);

        Label statusChip = new Label(subTask.completed() ? "DONE" : "Pendiente");
        statusChip.setStyle(STATUS_CHIP_STYLE);

        Button complete = new Button(subTask.completed() ? "Descompletar" : "Completar");
        complete.setStyle(COMPLETE_BTN_STYLE);
        complete.setDisable(isActionBlocked());
        complete.setOnAction(e -> toggleSubTask(subTask, !subTask.completed()));

        String descText = (subTask.description() == null || subTask.description().isBlank()) ? "(sin detalle)" : subTask.description();
        Label desc = new Label(descText);
        desc.setStyle(SUBTASK_DESC_STYLE);
        desc.setWrapText(true);

        Button edit = new Button("Editar");
        edit.setStyle(EDIT_BTN_STYLE);
        edit.setDisable(isActionBlocked());
        edit.setOnAction(e -> editSubTask(subTask));

        Button remove = new Button("Eliminar");
        remove.setStyle(REMOVE_BTN_STYLE);
        remove.setDisable(isActionBlocked());
        remove.setOnAction(e -> removeSubTask(subTask));

        HBox top = new HBox(8, title, typeChip, statusChip, spacer(), complete, edit, remove);
        top.setAlignment(Pos.CENTER_LEFT);

        VBox row = new VBox(5, top, desc);
        row.setStyle(SUBTASK_ROW_STYLE);
        return row;
    }

    private HBox buildCheckItemRow(CheckItem checkItem) {
        CheckBox cb = new CheckBox(checkItem.name());
        cb.setSelected(checkItem.checked());
        cb.setStyle("-fx-text-fill: #ecf0f1; -fx-font-size: 12px;");
        cb.setDisable(isActionBlocked());
        cb.setOnAction(e -> toggleCheckItem(checkItem, cb.isSelected()));

        Button remove = new Button("Eliminar");
        remove.setStyle(REMOVE_BTN_STYLE);
        remove.setDisable(isActionBlocked());
        remove.setOnAction(e -> removeCheckItem(checkItem));

        HBox row = new HBox(8, cb, spacer(), remove);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setStyle("-fx-padding: 4 2 4 2;");
        return row;
    }

    // Utilidades y helpers
    private CompletableFuture<Board> syncCardTags(List<String> selectedTagIds) {
        List<String> oldTags = currentCard.tagIds() == null ? List.of() : currentCard.tagIds();
        List<String> newTags = selectedTagIds == null ? List.of() : selectedTagIds;

        CompletableFuture<Board> chain = CompletableFuture.completedFuture(null);

        for (String oldTag : oldTags) {
            if (!newTags.contains(oldTag)) {
                chain = chain.thenCompose(v -> boardService.removeTagFromCard(boardId, cardId, oldTag));
            }
        }

        for (String newTag : newTags) {
            if (!oldTags.contains(newTag)) {
                chain = chain.thenCompose(v -> boardService.addTagToCard(boardId, cardId, newTag));
            }
        }

        return chain.thenCompose(v -> boardService.getBoardById(boardId));
    }

    private void applyLockState() {
        boolean disable = isActionBlocked();
        btnEditarGeneral.setDisable(disable);
        btnEliminar.setDisable(disable);
        btnGestionarTags.setDisable(disable);
        btnCompletar.setDisable(disable || isInDoneList());
        btnMover.setDisable(disable || cmbMoverDestino.getItems().isEmpty());
        btnAddItem.setDisable(disable);
        txtNuevoItem.setDisable(disable);
        txtNuevoDetalle.setDisable(disable);
    }

    private void applyInputTheme() {
        txtNuevoItem.setStyle(INPUT_STYLE);
        txtNuevoDetalle.setStyle(INPUT_STYLE);
    }

    private void styleVerticalScrollPane(ScrollPane sp) {
        if (sp == null) return;
        Platform.runLater(() -> Platform.runLater(() -> {
            if (sp.getScene() == null) return;
            sp.applyCss();
            sp.layout();
            sp.setStyle("-fx-background: transparent; -fx-background-color: transparent;");

            applyStyleToScrollPaneNodes(sp, ".viewport", "-fx-background-color: transparent;");
            applyStyleToScrollPaneNodes(sp, ".scroll-bar:vertical", "-fx-background-color: rgba(255,255,255,0.10); -fx-background-radius: 8; -fx-padding: 2;");
            applyStyleToScrollPaneNodes(sp, ".scroll-bar:vertical .thumb", "-fx-background-color: linear-gradient(to bottom, #6a11cb, #2575fc); -fx-background-radius: 8;");
            applyStyleToScrollPaneNodes(sp, ".scroll-bar:vertical .track", "-fx-background-color: rgba(255,255,255,0.10); -fx-background-radius: 8;");
            applyStyleToScrollPaneNodes(sp, ".increment-button, .decrement-button", "-fx-background-color: transparent; -fx-padding: 0;");
        }));
    }

    private void applyStyleToScrollPaneNodes(ScrollPane sp, String selector, String style) {
        sp.lookupAll(selector).forEach(n -> n.setStyle(style));
    }

    private boolean isTaskType() {
        return "TASK".equalsIgnoreCase(currentCard.type());
    }

    private boolean isInDoneList() {
        return boardLists.stream()
                .filter(l -> Objects.equals(l.id(), sourceListId))
                .findFirst()
                .map(CardList::undroppable)
                .orElse(false);
    }

    private boolean isActionBlocked() {
        return boardLocked || operationInProgress;
    }

    private List<CardList> availableMoveTargets() {
        return boardLists.stream()
                .filter(l -> !Objects.equals(l.id(), sourceListId))
                .filter(l -> !isInDoneList() || !l.undroppable())
                .toList();
    }

    private CardList findTargetListByTitle(String title) {
        if (title == null) return null;
        return availableMoveTargets().stream()
                .filter(l -> Objects.equals(l.title(), title))
                .findFirst().orElse(null);
    }

    private Tag findTag(String id) {
        return boardTags.stream().filter(t -> Objects.equals(t.id(), id)).findFirst().orElse(null);
    }

    private Label createEmptyLabel(String text) {
        Label l = new Label(text);
        l.setStyle(EMPTY_LABEL_STYLE);
        return l;
    }

    private Region spacer() {
        Region r = new Region();
        HBox.setHgrow(r, Priority.ALWAYS);
        return r;
    }

    private void toggleNodeVisibility(Node node, boolean isVisible) {
        node.setVisible(isVisible);
        node.setManaged(isVisible);
    }

    private String getTrimmedText(TextInputControl input) {
        return input.getText() == null ? "" : input.getText().trim();
    }

    private String safeColor(String colorHex) {
        if (colorHex == null || colorHex.isBlank()) return "#7f8c8d";
        return colorHex.startsWith("#") ? colorHex : "#" + colorHex;
    }

    private String bestContrastingTextColor(String hexColor) {
        try {
            String clean = hexColor == null ? "" : hexColor.replace("#", "");
            if (clean.length() != 6) return "#ffffff";
            int r = Integer.parseInt(clean.substring(0, 2), 16);
            int g = Integer.parseInt(clean.substring(2, 4), 16);
            int b = Integer.parseInt(clean.substring(4, 6), 16);
            double luminance = (0.2126 * r + 0.7152 * g + 0.0722 * b) / 255.0;
            return luminance > 0.60 ? "#1f2d3d" : "#ffffff";
        } catch (Exception ignored) {
            return "#ffffff";
        }
    }

    private String shortId(String id) {
        if (id == null) return "-";
        return id.length() <= 8 ? id : id.substring(0, 8) + "...";
    }

    private String friendlyCardCapacityError(Throwable ex, String fallback) {
        String raw = ex == null ? "" : String.valueOf(ex.getMessage());
        String normalized = raw.toLowerCase(Locale.ROOT);
        if (normalized.contains("ha alcanzado su límite máximo")
                || normalized.contains("lista llena")
                || normalized.contains("list full")
                || normalized.contains("max=")) {
            return "La lista destino está llena. Mueve o elimina alguna tarjeta y vuelve a intentarlo.";
        }
        return fallback;
    }

    private void closeModal() {
        if (btnCerrar != null && btnCerrar.getScene() != null) {
            Stage stage = (Stage) btnCerrar.getScene().getWindow();
            stage.close();
        }
    }

    // Puente de enrutamiento
    private static class ViewRouterAccess {
        private static Function<ControladorModalCardFX.CardModalConfig, Optional<ControladorModalCardFX.CardModalResult>> showModalCard;
        private static BiFunction<String, String, Boolean> confirm;
        private static TagsModalOp showModalTags;
        private static SubTaskModalOp showModalSubTask;

        static void init(
                Function<ControladorModalCardFX.CardModalConfig, Optional<ControladorModalCardFX.CardModalResult>> showModalCardFn,
                BiFunction<String, String, Boolean> confirmFn,
                TagsModalOp showModalTagsFn,
                SubTaskModalOp showModalSubTaskFn) {
            showModalCard = showModalCardFn;
            confirm = confirmFn;
            showModalTags = showModalTagsFn;
            showModalSubTask = showModalSubTaskFn;
        }

        static Optional<ControladorModalCardFX.CardModalResult> showModalCard(ControladorModalCardFX.CardModalConfig config) {
            return showModalCard == null ? Optional.empty() : showModalCard.apply(config);
        }

        static boolean confirm(String title, String message) {
            return confirm != null && confirm.apply(title, message);
        }

        static Optional<List<String>> showModalTags(String title, List<Tag> allTags, List<String> selectedTagIds) {
            return showModalTags == null ? Optional.empty() : showModalTags.apply(title, allTags, selectedTagIds);
        }

        static Optional<ControladorModalSubTaskFX.SubTaskModalResult> showModalSubTask(String title, String initialName, String initialDescription) {
            return showModalSubTask == null ? Optional.empty() : showModalSubTask.apply(title, initialName, initialDescription);
        }
    }

    public static void initRouterBridge(
            Function<ControladorModalCardFX.CardModalConfig, Optional<ControladorModalCardFX.CardModalResult>> showModalCardFn,
            BiFunction<String, String, Boolean> confirmFn,
            TagsModalOp showModalTagsFn,
            SubTaskModalOp showModalSubTaskFn) {
        ViewRouterAccess.init(showModalCardFn, confirmFn, showModalTagsFn, showModalSubTaskFn);
    }
}
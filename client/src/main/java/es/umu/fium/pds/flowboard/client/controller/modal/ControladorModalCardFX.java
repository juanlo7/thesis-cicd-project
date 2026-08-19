package es.umu.fium.pds.flowboard.client.controller.modal;

import es.umu.fium.pds.flowboard.client.model.Entities.Tag;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ControladorModalCardFX {

    private static final String TASK_TYPE = "TASK";
    private static final String CHECKLIST_TYPE = "CHECKLIST";

    private static final String INPUT_STYLE = """
            -fx-background-color: rgba(255,255,255,0.08);
            -fx-text-fill: #ecf0f1;
            -fx-prompt-text-fill: #95a5a6;
            -fx-background-radius: 12;
            -fx-border-color: #3a4a5c;
            -fx-border-radius: 12;
            -fx-padding: 9;
            """;

    private static final String AREA_STYLE = INPUT_STYLE + "-fx-control-inner-background: rgba(255,255,255,0.06);";

    private static final String TEXT_AREA_CONTENT_STYLE = "-fx-background-color: rgba(255,255,255,0.06); -fx-background-radius: 10;";
    private static final String ROW_BACKGROUND_STYLE = "-fx-background-color: rgba(255,255,255,0.06); -fx-background-radius: 10; -fx-padding: 7 9;";

    @FXML
    private Label lblTitulo;
    @FXML
    private ComboBox<String> cmbTipo;
    @FXML
    private TextField txtNombre;
    @FXML
    private TextArea txtDescripcion;
    @FXML
    private VBox boxItems;
    @FXML
    private Label lblItems;
    @FXML
    private TextArea txtItems;
    @FXML
    private VBox boxTags;
    @FXML
    private VBox contenedorTags;
    @FXML
    private ScrollPane scrollTags;
    @FXML
    private Button btnCancelar;

    private final CardModalConfig config;
    private Optional<CardModalResult> result = Optional.empty();

    public ControladorModalCardFX(CardModalConfig config) {
        this.config = config;
    }

    @FXML
    public void initialize() {
        lblTitulo.setText(config.title());

        setupTypeComboBox();
        setupInputFields();
        setupItemsSection();

        renderTags();
        styleVerticalScrollPane(scrollTags);
    }

    private void setupTypeComboBox() {
        ModalStyleUtils.styleComboBox(cmbTipo);
        cmbTipo.getItems().addAll(TASK_TYPE, CHECKLIST_TYPE);

        String initialValue = (config.initialType() == null) ? TASK_TYPE : config.initialType();
        cmbTipo.setValue(initialValue);
        cmbTipo.setDisable(config.lockType());

        cmbTipo.setOnAction(e -> updateItemsLabels(cmbTipo.getValue()));
    }

    private void setupInputFields() {
        txtNombre.setText(config.initialName() == null ? "" : config.initialName());
        txtDescripcion.setText(config.initialDescription() == null ? "" : config.initialDescription());

        txtNombre.setStyle(INPUT_STYLE);
        txtDescripcion.setStyle(AREA_STYLE);
        txtItems.setStyle(AREA_STYLE);

        styleTextAreaContentDark(txtDescripcion);
        styleTextAreaContentDark(txtItems);
    }

    private void setupItemsSection() {
        if (!config.showItems()) {
            hideNode(boxItems);
            return;
        }

        showNode(boxItems);
        updateItemsLabels(cmbTipo.getValue());

        if (config.initialItems() != null && !config.initialItems().isEmpty()) {
            txtItems.setText(String.join("\n", config.initialItems()));
        }
    }

    private void updateItemsLabels(String type) {
        boolean isTask = TASK_TYPE.equalsIgnoreCase(type);

        lblItems.setText(isTask
                ? "Subtareas (una por línea: Nombre :: Descripción)"
                : "Checks (uno por línea)");

        txtItems.setPromptText(isTask
                ? "Ej:\nDiseñar pantalla :: Ajustar layout de tablero\nProbar flujo :: Validar errores y mensajes"
                : "Ej:\nRevisar PR\nActualizar documentación");
    }

    private void renderTags() {
        contenedorTags.getChildren().clear();

        if (!config.showTags() || config.availableTags() == null || config.availableTags().isEmpty()) {
            hideNode(boxTags);
            return;
        }

        showNode(boxTags);
        config.availableTags().forEach(tag -> contenedorTags.getChildren().add(buildTagRow(tag)));
    }

    private HBox buildTagRow(Tag tag) {
        String color = safeColor(tag.colorHex());
        String textColor = bestContrastingTextColor(color);

        Label chip = new Label(tag.name());
        chip.setStyle("-fx-text-fill: " + textColor + "; -fx-font-size: 11px; -fx-font-weight: bold; " +
                "-fx-background-color: " + color + "; -fx-padding: 3 8; -fx-background-radius: 10;");

        CheckBox cb = new CheckBox();
        cb.setUserData(tag.id());
        boolean isSelected = config.preselectedTagIds() != null && config.preselectedTagIds().contains(tag.id());
        cb.setSelected(isSelected);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox row = new HBox(8, chip, spacer, cb);
        row.setStyle(ROW_BACKGROUND_STYLE);

        return row;
    }

    private void hideNode(Node node) {
        node.setVisible(false);
        node.setManaged(false);
    }

    private void showNode(Node node) {
        node.setVisible(true);
        node.setManaged(true);
    }

    private void styleTextAreaContentDark(TextArea area) {
        if (area == null) return;
        Platform.runLater(() -> Platform.runLater(() -> {
            area.lookupAll(".content").forEach(n -> n.setStyle(TEXT_AREA_CONTENT_STYLE));
            area.lookupAll(".viewport").forEach(n -> n.setStyle("-fx-background-color: transparent;"));
        }));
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

    @FXML
    void handleCancelar(ActionEvent event) {
        result = Optional.empty();
        closeModal();
    }

    @FXML
    void handleAceptar(ActionEvent event) {
        String name = getTrimmedText(txtNombre);
        if (name.isBlank()) {
            showError("El nombre de la tarjeta es obligatorio.");
            return;
        }

        String description = getTrimmedText(txtDescripcion);
        String type = cmbTipo.getValue();
        List<String> items = collectItems();
        List<String> selectedTagIds = collectSelectedTagIds();

        result = Optional.of(new CardModalResult(type, name, description, items, selectedTagIds));
        closeModal();
    }

    private String getTrimmedText(TextInputControl input) {
        return input.getText() == null ? "" : input.getText().trim();
    }

    private List<String> collectItems() {
        List<String> items = new ArrayList<>();
        if (!config.showItems()) return items;

        String raw = getTrimmedText(txtItems);
        if (raw.isBlank()) return items;

        for (String line : raw.split("\\R")) {
            String trimmed = line.trim();
            if (!trimmed.isBlank()) items.add(trimmed);
        }
        return items;
    }

    private List<String> collectSelectedTagIds() {
        List<String> selected = new ArrayList<>();
        for (Node node : contenedorTags.getChildren()) {
            if (node instanceof HBox row && row.getChildren().size() >= 3) {
                // CheckBox is the third element now (index 2) because we added chip, spacer, and cb
                Node lastNode = row.getChildren().get(2);
                if (lastNode instanceof CheckBox cb && cb.isSelected()) {
                    selected.add((String) cb.getUserData());
                }
            }
        }
        return selected;
    }

    public Optional<CardModalResult> getResult() {
        return result;
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error de validación");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void closeModal() {
        if (btnCancelar != null && btnCancelar.getScene() != null) {
            Stage stage = (Stage) btnCancelar.getScene().getWindow();
            stage.close();
        }
    }

    private String safeColor(String colorHex) {
        if (colorHex == null || colorHex.isBlank()) return "#7f8c8d";
        return colorHex.startsWith("#") ? colorHex : "#" + colorHex;
    }

    private String bestContrastingTextColor(String hexColor) {
        try {
            String clean = hexColor.replace("#", "");
            int r = Integer.parseInt(clean.substring(0, 2), 16);
            int g = Integer.parseInt(clean.substring(2, 4), 16);
            int b = Integer.parseInt(clean.substring(4, 6), 16);
            double luminance = (0.2126 * r + 0.7152 * g + 0.0722 * b) / 255.0;
            return luminance > 0.60 ? "#1f2d3d" : "#ffffff";
        } catch (Exception ignored) {
            return "#ffffff";
        }
    }

    public record CardModalConfig(
            String title,
            String initialType,
            boolean lockType,
            String initialName,
            String initialDescription,
            List<String> initialItems,
            List<Tag> availableTags,
            List<String> preselectedTagIds,
            boolean showItems,
            boolean showTags
    ) {
    }

    public record CardModalResult(
            String type,
            String name,
            String description,
            List<String> items,
            List<String> selectedTagIds
    ) {
    }
}
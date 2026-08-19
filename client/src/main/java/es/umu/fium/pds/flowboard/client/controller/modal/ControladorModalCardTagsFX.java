package es.umu.fium.pds.flowboard.client.controller.modal;

import es.umu.fium.pds.flowboard.client.model.Entities.Tag;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.util.*;

public class ControladorModalCardTagsFX {

    @FXML
    private Label lblTitulo;
    @FXML
    private Label lblCount;
    @FXML
    private ScrollPane scrollTags;
    @FXML
    private VBox contenedorTags;
    @FXML
    private Button btnCancelar;
    @FXML
    private Button btnGuardar;

    private final String title;
    private final List<Tag> allTags;
    private final Set<String> selected;
    private Optional<List<String>> result = Optional.empty();

    public ControladorModalCardTagsFX(String title, List<Tag> allTags, List<String> selectedTagIds) {
        this.title = title;
        this.allTags = allTags == null ? List.of() : allTags;
        this.selected = new HashSet<>(selectedTagIds == null ? List.of() : selectedTagIds);
    }

    @FXML
    public void initialize() {
        lblTitulo.setText(title == null || title.isBlank() ? "Etiquetas" : title);
        renderTags();
        styleVerticalScrollPane(scrollTags);
        updateCount();
    }

    @FXML
    void handleCancelar() {
        result = Optional.empty();
        close();
    }

    @FXML
    void handleGuardar() {
        result = Optional.of(new ArrayList<>(selected));
        close();
    }

    public Optional<List<String>> getResult() {
        return result;
    }

    private void renderTags() {
        contenedorTags.getChildren().clear();
        if (allTags.isEmpty()) {
            Label empty = new Label("No hay etiquetas en el tablero");
            empty.setStyle("-fx-text-fill: #95a5a6; -fx-font-size: 12px;");
            contenedorTags.getChildren().add(empty);
            return;
        }
        for (Tag tag : allTags) {
            contenedorTags.getChildren().add(buildTagRow(tag));
        }
    }

    private HBox buildTagRow(Tag tag) {
        String color = safeColor(tag.colorHex());
        Label chip = new Label(tag.name());
        chip.setStyle("-fx-text-fill: " + bestContrastingTextColor(color) + "; -fx-font-size: 11px; -fx-font-weight: bold; " +
                "-fx-background-color: " + color + "; -fx-padding: 3 8; -fx-background-radius: 10;");

        CheckBox cb = new CheckBox();
        cb.setSelected(selected.contains(tag.id()));
        cb.setStyle("-fx-text-fill: #ecf0f1;");
        cb.selectedProperty().addListener((obs, oldV, isSelected) -> {
            if (isSelected) selected.add(tag.id());
            else selected.remove(tag.id());
            updateCount();
        });

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox row = new HBox(8, chip, spacer, cb);
        row.setStyle("-fx-background-color: rgba(255,255,255,0.06); -fx-background-radius: 10; -fx-padding: 7 9;");
        return row;
    }

    private void updateCount() {
        lblCount.setText(selected.size() + " seleccionadas");
    }

    private void styleVerticalScrollPane(ScrollPane sp) {
        if (sp == null) return;
        Platform.runLater(() -> Platform.runLater(() -> {
            if (sp.getScene() == null) return;
            sp.applyCss();
            sp.layout();
            sp.setStyle("-fx-background: transparent; -fx-background-color: transparent;");
            sp.lookupAll(".viewport")
                    .forEach(n -> n.setStyle("-fx-background-color: transparent;"));
            sp.lookupAll(".scroll-bar:vertical")
                    .forEach(n -> n.setStyle("-fx-background-color: rgba(255,255,255,0.10); -fx-background-radius: 8; -fx-padding: 2;"));
            sp.lookupAll(".scroll-bar:vertical .thumb")
                    .forEach(n -> n.setStyle("-fx-background-color: linear-gradient(to bottom, #6a11cb, #2575fc); -fx-background-radius: 8;"));
            sp.lookupAll(".scroll-bar:vertical .track")
                    .forEach(n -> n.setStyle("-fx-background-color: rgba(255,255,255,0.10); -fx-background-radius: 8;"));
            sp.lookupAll(".increment-button, .decrement-button")
                    .forEach(n -> n.setStyle("-fx-background-color: transparent; -fx-padding: 0;"));
        }));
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

    private void close() {
        Stage stage = (Stage) btnCancelar.getScene().getWindow();
        stage.close();
    }
}
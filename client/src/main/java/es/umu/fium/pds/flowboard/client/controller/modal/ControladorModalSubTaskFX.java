package es.umu.fium.pds.flowboard.client.controller.modal;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.util.Optional;

public class ControladorModalSubTaskFX {
    @FXML private Label lblTitulo;
    @FXML private TextField txtNombre;
    @FXML private TextArea txtDescripcion;
    @FXML private Button btnCancelar;

    private final String title;
    private final String initialName;
    private final String initialDescription;
    private Optional<SubTaskModalResult> result = Optional.empty();

    public ControladorModalSubTaskFX(String title, String initialName, String initialDescription) {
        this.title = title;
        this.initialName = initialName;
        this.initialDescription = initialDescription;
    }

    @FXML
    public void initialize() {
        lblTitulo.setText(title == null ? "Editar subtarea" : title);
        txtNombre.setText(initialName == null ? "" : initialName);
        txtDescripcion.setText(initialDescription == null ? "" : initialDescription);

        String input = "-fx-background-color: rgba(255,255,255,0.08); -fx-text-fill: #ecf0f1; " +
                "-fx-prompt-text-fill: #95a5a6; -fx-background-radius: 12; -fx-border-color: #3a4a5c; " +
                "-fx-border-radius: 12; -fx-padding: 9;";
        txtNombre.setStyle(input);
        txtDescripcion.setStyle(input + "-fx-control-inner-background: rgba(255,255,255,0.06);");

        Platform.runLater(() -> Platform.runLater(() -> {
            txtDescripcion.lookupAll(".content").forEach(n -> n.setStyle("-fx-background-color: rgba(255,255,255,0.06);"));
            txtDescripcion.lookupAll(".viewport").forEach(n -> n.setStyle("-fx-background-color: transparent;"));
        }));
    }

    @FXML
    void handleCancelar() {
        result = Optional.empty();
        close();
    }

    @FXML
    void handleGuardar() {
        String name = txtNombre.getText() == null ? "" : txtNombre.getText().trim();
        String desc = txtDescripcion.getText() == null ? "" : txtDescripcion.getText().trim();
        if (name.isBlank()) return;
        result = Optional.of(new SubTaskModalResult(name, desc));
        close();
    }

    public Optional<SubTaskModalResult> getResult() {
        return result;
    }

    private void close() {
        ((Stage) btnCancelar.getScene().getWindow()).close();
    }

    public record SubTaskModalResult(String name, String description) {}
}

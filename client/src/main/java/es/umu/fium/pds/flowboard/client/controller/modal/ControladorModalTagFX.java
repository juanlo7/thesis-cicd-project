package es.umu.fium.pds.flowboard.client.controller.modal;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.util.Optional;
import java.util.regex.Pattern;

public class ControladorModalTagFX {

    private static final Pattern HEX_COLOR_PATTERN = Pattern.compile("^#?[0-9A-Fa-f]{6}$");

    @FXML
    private Label lblTitulo;
    @FXML
    private TextField txtNombre;
    @FXML
    private TextField txtColor;
    @FXML
    private Label lblPreview;
    @FXML
    private Label lblColorValidacion;
    @FXML
    private Label lblError;
    @FXML
    private Button btnCancelar;
    @FXML
    private Button btnAceptar;

    private final String titulo;
    private final String initialName;
    private final String initialColor;
    private final String acceptText;
    private Optional<TagModalResult> result = Optional.empty();

    public ControladorModalTagFX(String titulo, String initialName, String initialColor, String acceptText) {
        this.titulo = titulo;
        this.initialName = initialName;
        this.initialColor = initialColor;
        this.acceptText = acceptText;
    }

    @FXML
    public void initialize() {
        lblTitulo.setText(titulo == null || titulo.isBlank() ? "Etiqueta" : titulo);
        btnAceptar.setText(acceptText == null || acceptText.isBlank() ? "Guardar" : acceptText);
        String inputStyle = "-fx-background-color: rgba(255,255,255,0.08); " +
                "-fx-text-fill: #ecf0f1; -fx-prompt-text-fill: #95a5a6; " +
                "-fx-background-radius: 12; -fx-border-color: #3a4a5c; -fx-border-radius: 12; -fx-padding: 9;";
        txtNombre.setStyle(inputStyle);
        txtColor.setStyle(inputStyle);

        txtNombre.setText(initialName == null ? "" : initialName);
        txtColor.setText(initialColor == null || initialColor.isBlank() ? "#3A86FF" : initialColor);

        txtNombre.textProperty().addListener((obs, oldV, newV) -> validateAndRender());
        txtColor.textProperty().addListener((obs, oldV, newV) -> validateAndRender());

        validateAndRender();
    }

    @FXML
    void handleCancelar(ActionEvent event) {
        result = Optional.empty();
        closeModal();
    }

    @FXML
    void handleAceptar(ActionEvent event) {
        String name = txtNombre.getText() == null ? "" : txtNombre.getText().trim();
        String color = txtColor.getText() == null ? "" : txtColor.getText().trim();
        if (name.isBlank()) {
            setError("El nombre de la etiqueta es obligatorio.");
            return;
        }
        if (!isValidHexColor(color)) {
            setError("Color inválido. Usa formato #RRGGBB.");
            return;
        }
        clearError();
        result = Optional.of(new TagModalResult(name, normalizeHexColor(color)));
        closeModal();
    }

    public Optional<TagModalResult> getResult() {
        return result;
    }

    private void validateAndRender() {
        String name = txtNombre.getText() == null ? "" : txtNombre.getText().trim();
        String colorRaw = txtColor.getText() == null ? "" : txtColor.getText().trim();
        boolean validName = !name.isBlank();
        boolean validColor = isValidHexColor(colorRaw);

        String previewName = validName ? name : "Etiqueta";
        String previewColor = validColor ? normalizeHexColor(colorRaw) : "#7f8c8d";
        String textColor = bestContrastingTextColor(previewColor);

        lblPreview.setText(previewName);
        lblPreview.setStyle("-fx-text-fill: " + textColor + "; -fx-font-weight: bold; -fx-padding: 4 10; " +
                "-fx-background-color: " + previewColor + "; -fx-background-radius: 12;");

        if (validColor) {
            lblColorValidacion.setText("Color válido");
            lblColorValidacion.setStyle("-fx-text-fill: #2ecc71; -fx-font-size: 11px;");
        } else {
            lblColorValidacion.setText("Formato inválido");
            lblColorValidacion.setStyle("-fx-text-fill: #e67e22; -fx-font-size: 11px;");
        }

        btnAceptar.setDisable(!validName || !validColor);

        if (validName && validColor) {
            clearError();
        }
    }

    private void setError(String message) {
        lblError.setText(message == null ? "" : message);
        lblError.setVisible(true);
        lblError.setManaged(true);
    }

    private void clearError() {
        lblError.setText("");
        lblError.setVisible(false);
        lblError.setManaged(false);
    }

    private boolean isValidHexColor(String raw) {
        if (raw == null) return false;
        return HEX_COLOR_PATTERN.matcher(raw.trim()).matches();
    }

    private String normalizeHexColor(String raw) {
        String v = raw == null ? "" : raw.trim();
        return v.startsWith("#") ? v.toUpperCase() : ("#" + v.toUpperCase());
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

    private void closeModal() {
        Stage stage = (Stage) btnCancelar.getScene().getWindow();
        stage.close();
    }

    public record TagModalResult(String name, String colorHex) {
    }
}

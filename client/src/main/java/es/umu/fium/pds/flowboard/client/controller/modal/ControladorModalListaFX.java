package es.umu.fium.pds.flowboard.client.controller.modal;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.math.BigInteger;
import java.util.Optional;

public class ControladorModalListaFX {
    private static final long MAX_ALLOWED_SIZE = 1_000_000L;

    @FXML private Label lblTitulo;
    @FXML private TextField txtNombre;
    @FXML private TextField txtMaxSize;
    @FXML private Label lblError;
    @FXML private Button btnCancelar;

    private final String title;
    private final String initialName;
    private final Long initialMaxSize;
    private Optional<ListModalResult> result = Optional.empty();

    public ControladorModalListaFX(String title, String initialName, Long initialMaxSize) {
        this.title = title;
        this.initialName = initialName;
        this.initialMaxSize = initialMaxSize;
    }

    @FXML
    public void initialize() {
        lblTitulo.setText(title == null ? "Nueva lista" : title);
        txtNombre.setText(initialName == null ? "" : initialName);
        txtMaxSize.setText(String.valueOf(initialMaxSize == null ? 50L : initialMaxSize));

        String input = "-fx-background-color: rgba(255,255,255,0.08); -fx-text-fill: #ecf0f1; " +
                "-fx-prompt-text-fill: #95a5a6; -fx-background-radius: 12; -fx-border-color: #3a4a5c; " +
                "-fx-border-radius: 12; -fx-padding: 9;";
        txtNombre.setStyle(input);
        txtMaxSize.setStyle(input);
        hideError();
    }

    @FXML
    void handleCancelar() {
        result = Optional.empty();
        close();
    }

    @FXML
    void handleGuardar() {
        String name = txtNombre.getText() == null ? "" : txtNombre.getText().trim();
        String rawMax = txtMaxSize.getText() == null ? "" : txtMaxSize.getText().trim();

        if (name.isBlank()) {
            showError("El nombre de la lista es obligatorio.");
            return;
        }

        try {
            BigInteger raw = new BigInteger(rawMax);
            if (raw.compareTo(BigInteger.valueOf(MAX_ALLOWED_SIZE)) > 0) {
                showError("El número es demasiado grande (máximo " + MAX_ALLOWED_SIZE + ").");
                return;
            }

            long max = raw.longValueExact();
            if (max <= 0) {
                showError("El tamaño máximo debe ser mayor que 0.");
                return;
            }
            hideError();
            result = Optional.of(new ListModalResult(name, max));
            close();
        } catch (NumberFormatException e) {
            showError("El tamaño máximo debe ser numérico.");
        } catch (ArithmeticException e) {
            showError("El número es demasiado grande (máximo " + MAX_ALLOWED_SIZE + ").");
        } catch (Exception e) {
            showError("El tamaño máximo debe ser numérico.");
        }
    }

    public Optional<ListModalResult> getResult() {
        return result;
    }

    private void showError(String text) {
        lblError.setText(text == null || text.isBlank() ? " " : text);
    }

    private void hideError() {
        lblError.setText(" ");
    }

    private void close() {
        ((Stage) btnCancelar.getScene().getWindow()).close();
    }

    public record ListModalResult(String name, Long maxSize) {}
}

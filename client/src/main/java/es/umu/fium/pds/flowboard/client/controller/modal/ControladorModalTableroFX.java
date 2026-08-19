package es.umu.fium.pds.flowboard.client.controller.modal;

import es.umu.fium.pds.flowboard.client.model.service.BoardService;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.math.BigInteger;

import static es.umu.fium.pds.flowboard.client.controller.utils.AlertUtils.showAlert;

public class ControladorModalTableroFX {

    private static final long MAX_ALLOWED_SIZE = 1_000_000L;

    @FXML
    private TextField txtName;

    @FXML
    private TextField txtDefaultListTitle;

    @FXML
    private TextField txtFinishedListTitle;

    @FXML
    private TextField txtDefaultMaxSize;

    @FXML
    private TextField txtFinishedMaxSize;

    @FXML
    private Button btnCancelar;

    @FXML
    private Button btnCrear;

    private final BoardService boardService;
    private Runnable onSuccessCallback; //Funcion que se ejecutará si tiene éxito la creación del tablero

    public ControladorModalTableroFX(BoardService boardService) {
        this.boardService = boardService;
    }

    public void setOnSuccessCallback(Runnable onSuccessCallback) {
        this.onSuccessCallback = onSuccessCallback;
    }

    @FXML
    public void initialize() {
        String inputStyle = "-fx-background-color: rgba(255,255,255,0.08); " +
                "-fx-text-fill: #ecf0f1; -fx-prompt-text-fill: #95a5a6; " +
                "-fx-background-radius: 12; -fx-border-color: #3a4a5c; -fx-border-radius: 12; -fx-padding: 8;";
        txtName.setStyle(inputStyle);
        txtDefaultListTitle.setStyle(inputStyle);
        txtFinishedListTitle.setStyle(inputStyle);
        txtDefaultMaxSize.setStyle(inputStyle);
        txtFinishedMaxSize.setStyle(inputStyle);
    }

    @FXML
    void handleCancelar(ActionEvent event) {
        closeModal();
    }

    @FXML
    void handleConfirmarCreacion(ActionEvent event) {
        String name = txtName.getText().trim();
        String defaultList = txtDefaultListTitle.getText().trim();
        String finishedList = txtFinishedListTitle.getText().trim();
        String defaultMaxSizeStr = txtDefaultMaxSize.getText().trim();
        String finishedMaxSizeStr = txtFinishedMaxSize.getText().trim();

        if (name.isEmpty() || defaultList.isEmpty() || finishedList.isEmpty()
                || defaultMaxSizeStr.isEmpty() || finishedMaxSizeStr.isEmpty()) {
            showAlert(Alert.AlertType.ERROR, "Error de validación", "Todos los campos son obligatorios.");
            return;
        }

        Long defaultMaxSize = parseMaxSize(defaultMaxSizeStr, "inicial");
        if (defaultMaxSize == null) {
            return;
        }

        Long finishedMaxSize = parseMaxSize(finishedMaxSizeStr, "de finalizados");
        if (finishedMaxSize == null) {
            return;
        }

        btnCrear.setDisable(true);
        boardService.createBoard(name, defaultList, finishedList, defaultMaxSize, finishedMaxSize)
                .thenAccept(error -> {
                    javafx.application.Platform.runLater(() -> {
                        btnCrear.setDisable(false);
                        if (error != null && !error.isEmpty()) {
                            showAlert(Alert.AlertType.ERROR, "Error al crear el tablero", error);
                        } else {
                            showAlert(Alert.AlertType.INFORMATION, "Éxito", "El tablero se ha creado correctamente.");
                            if (onSuccessCallback != null) onSuccessCallback.run();
                            closeModal();
                        }
                    });
                });
    }

    private Long parseMaxSize(String rawValue, String listLabel) {
        try {
            BigInteger parsed = new BigInteger(rawValue);
            if (parsed.compareTo(BigInteger.ONE) < 0) {
                showAlert(Alert.AlertType.ERROR, "Error de validación",
                        "El límite " + listLabel + " debe ser un número entero positivo.");
                return null;
            }
            if (parsed.compareTo(BigInteger.valueOf(MAX_ALLOWED_SIZE)) > 0) {
                showAlert(Alert.AlertType.ERROR, "Error de validación",
                        "El límite " + listLabel + " es demasiado grande (máximo " + MAX_ALLOWED_SIZE + ").");
                return null;
            }
            return parsed.longValueExact();
        } catch (NumberFormatException | ArithmeticException e) {
            showAlert(Alert.AlertType.ERROR, "Error de validación",
                    "El límite " + listLabel + " debe ser un número entero positivo.");
            return null;
        }
    }

    private void closeModal() {
        Stage stage = (Stage) btnCancelar.getScene().getWindow();
        stage.close();
    }
}

package es.umu.fium.pds.flowboard.client.controller.modal;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.util.Optional;

public class ControladorModalTextoFX {
    @FXML
    private Label lblTitulo;
    @FXML
    private Label lblPrompt;
    @FXML
    private TextField txtValor;
    @FXML
    private Button btnCancelar;
    @FXML
    private Button btnAceptar;
    private final String titulo;
    private final String prompt;
    private final String valorPorDefecto;
    private Optional<String> result = Optional.empty();

    public ControladorModalTextoFX(String titulo, String prompt, String valorPorDefecto) {
        this.titulo = titulo;
        this.prompt = prompt;
        this.valorPorDefecto = valorPorDefecto;
    }

    @FXML
    public void initialize() {
        lblTitulo.setText(titulo == null ? "Entrada" : titulo);
        lblPrompt.setText(prompt == null ? "" : prompt);
        txtValor.setText(valorPorDefecto == null ? "" : valorPorDefecto);
        txtValor.setStyle("-fx-background-color: rgba(255,255,255,0.08); " +
                "-fx-text-fill: #ecf0f1; -fx-prompt-text-fill: #95a5a6; " +
                "-fx-background-radius: 12; -fx-border-color: #3a4a5c; -fx-border-radius: 12; -fx-padding: 10;");
        txtValor.requestFocus();
        txtValor.positionCaret(txtValor.getText().length());
    }

    @FXML
    void handleCancelar(ActionEvent event) {
        result = Optional.empty();
        closeModal();
    }

    @FXML
    void handleAceptar(ActionEvent event) {
        result = Optional.ofNullable(txtValor.getText());
        closeModal();
    }

    public Optional<String> getResult() {
        return result;
    }

    private void closeModal() {
        Stage stage = (Stage) btnCancelar.getScene().getWindow();
        stage.close();
    }
}

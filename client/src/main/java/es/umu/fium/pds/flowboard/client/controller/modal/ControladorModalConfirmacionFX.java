package es.umu.fium.pds.flowboard.client.controller.modal;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.stage.Stage;

public class ControladorModalConfirmacionFX {
    @FXML
    private Label lblTitulo;
    @FXML
    private Label lblMensaje;
    @FXML
    private Button btnCancelar;
    @FXML
    private Button btnConfirmar;
    private final String titulo;
    private final String mensaje;
    private boolean confirmed = false;

    public ControladorModalConfirmacionFX(String titulo, String mensaje) {
        this.titulo = titulo;
        this.mensaje = mensaje;
    }

    @FXML
    public void initialize() {
        lblTitulo.setText(titulo == null ? "Confirmación" : titulo);
        lblMensaje.setText(mensaje == null ? "" : mensaje);
    }

    @FXML
    void handleCancelar(ActionEvent event) {
        confirmed = false;
        closeModal();
    }

    @FXML
    void handleConfirmar(ActionEvent event) {
        confirmed = true;
        closeModal();
    }

    public boolean isConfirmed() {
        return confirmed;
    }

    private void closeModal() {
        Stage stage = (Stage) btnCancelar.getScene().getWindow();
        stage.close();
    }
}
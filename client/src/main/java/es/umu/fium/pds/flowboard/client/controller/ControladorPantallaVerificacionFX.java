package es.umu.fium.pds.flowboard.client.controller;

import es.umu.fium.pds.flowboard.client.core.ViewRouter;
import es.umu.fium.pds.flowboard.client.model.service.AuthService;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextField;

import static es.umu.fium.pds.flowboard.client.controller.utils.AlertUtils.showAlert;

public class ControladorPantallaVerificacionFX {

    @FXML
    private Button btnVerificar;

    @FXML
    private Button btnVolverRegistro;

    @FXML
    private TextField txtCodigoVerificacion;

    @FXML
    private ProgressIndicator progressIndicator;

    private final AuthService authService;
    private final ViewRouter viewRouter;

    public ControladorPantallaVerificacionFX(AuthService authService, ViewRouter viewRouter){
        this.authService = authService;
        this.viewRouter = viewRouter;
    }

    @FXML
    void handleVerificarCodigo(ActionEvent event) {
        String codigo = txtCodigoVerificacion.getText();

        if (codigo.length() != 3) {
            showAlert(Alert.AlertType.ERROR, "Error", "El código debe tener 3 dígitos.");
        }

        progressIndicator.setVisible(true);
        btnVerificar.setDisable(false);
        btnVolverRegistro.setDisable(true);

        authService.validate(codigo)
                .thenAccept(resultado -> {
                    Platform.runLater(() -> {
                        progressIndicator.setVisible(false);
                        btnVerificar.setDisable(false);
                        btnVolverRegistro.setDisable(false);

                        if (resultado.isEmpty()) {
                            showAlert(Alert.AlertType.CONFIRMATION, "Éxito", "Registro exitoso!");
                            viewRouter.showPrincipal(); //Acceso a la aplicación principal
                        } else {
                            showAlert(Alert.AlertType.ERROR, "Error", resultado);
                        }
                    });
                })
                .exceptionally(ex -> {
                    Platform.runLater(() -> {
                        progressIndicator.setVisible(false);
                        btnVerificar.setDisable(false);
                        btnVolverRegistro.setDisable(false);
                        System.err.println("Error grave: " + ex.getMessage());
                    });
                    return null;
                });
    }

    @FXML
    void handleVolverRegistro(ActionEvent event) {
        viewRouter.showRegistro();
    }

}

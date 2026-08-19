package es.umu.fium.pds.flowboard.client.controller;

import es.umu.fium.pds.flowboard.client.core.ViewRouter;
import es.umu.fium.pds.flowboard.client.model.service.AuthService;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextField;

import static es.umu.fium.pds.flowboard.client.controller.utils.AlertUtils.showAlert;

public class ControladorPantallaRegistroFX {

    @FXML
    private Button btnFinalizarRegistro;

    @FXML
    private Button btnVolver;

    @FXML
    private PasswordField txtConfirmPassword;

    @FXML
    private TextField txtEmail;

    @FXML
    private TextField txtNombre;

    @FXML
    private PasswordField txtPassword;

    @FXML
    private ProgressIndicator progressIndicator;

    private final AuthService authService;
    private final ViewRouter viewRouter;

    public ControladorPantallaRegistroFX(AuthService authService, ViewRouter viewRouter) {
        this.authService = authService;
        this.viewRouter = viewRouter;
    }

    @FXML
    void handleFinalizarRegistro(ActionEvent event) {
        String username = txtNombre.getText();
        String email = txtEmail.getText();
        String password = txtPassword.getText();
        String confirmPassword = txtConfirmPassword.getText();

        if (username.trim().isEmpty() || email.trim().isEmpty() || password.trim().isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Campos vacíos", "Por favor, completa todos los campos.");
            return;
        }

        if (!password.equals(confirmPassword)) {
            showAlert(Alert.AlertType.WARNING, "Contraseña no coincide", "Las contraseñas no coinciden.");
            return;
        }

        progressIndicator.setVisible(true);
        btnFinalizarRegistro.setDisable(true);

        //Register es asincrono y devuelve una promesa
        authService.register(txtNombre.getText(), txtPassword.getText(), txtEmail.getText())
                .thenAccept(resultado -> {
                    //La ui solo se puede modificar desde su hilo, hay que añadir la nueva escena a la lista de colas con runLater
                    Platform.runLater(() -> {
                        progressIndicator.setVisible(false);
                        btnFinalizarRegistro.setDisable(false);

                        if (resultado.equals("\"Usuario registrado correctamente\"")) {
                            showAlert(Alert.AlertType.CONFIRMATION, "Éxito", "Registro exitoso!");
                            viewRouter.showVerificacion();
                        } else {
                            showAlert(Alert.AlertType.ERROR, "Error", resultado);
                        }
                    });
                })
                .exceptionally(ex -> {
                    Platform.runLater(() -> {
                        progressIndicator.setVisible(false);
                        btnFinalizarRegistro.setDisable(false);
                        System.err.println("Error grave: " + ex.getMessage());
                    });
                    return null;
                });
    }

    @FXML
    void handleLogin(ActionEvent event) {
        viewRouter.showLogin();
    }
}

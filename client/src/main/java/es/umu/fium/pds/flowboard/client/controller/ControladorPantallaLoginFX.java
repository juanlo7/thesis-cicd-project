package es.umu.fium.pds.flowboard.client.controller;

import es.umu.fium.pds.flowboard.client.core.ViewRouter;
import es.umu.fium.pds.flowboard.client.model.service.AuthService;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

public class ControladorPantallaLoginFX {

    @FXML
    private Button btnLoginSubmit;

    @FXML
    private Button btnVolverInicio;

    @FXML
    private PasswordField txtPassword;

    @FXML
    private TextField txtEmail;

    private final AuthService authService;
    private final ViewRouter viewRouter;

    public ControladorPantallaLoginFX(AuthService authService, ViewRouter viewRouter) {
        this.authService = authService;
        this.viewRouter = viewRouter;
    }

    @FXML
    void handleLoginSubmit(ActionEvent event) {
        String email = txtEmail.getText();
        String password = txtPassword.getText();

        if (email.trim().isEmpty() || password.trim().isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Campos vacíos", "Por favor, introduce usuario y contraseña.");
            return;
        }

        btnLoginSubmit.setDisable(true);

        authService.login(email, password).thenAccept(response -> {
            Platform.runLater(() -> {
                btnLoginSubmit.setDisable(false);
                if (response.isEmpty()) {
                    showAlert(Alert.AlertType.INFORMATION, "Éxito", "Bienvenido!");
                    viewRouter.showPrincipal();
                } else {
                    showAlert(Alert.AlertType.ERROR, "Error", "Credenciales incorrectas.");
                }
            });
        }).exceptionally(ex -> {
            Platform.runLater(() -> {
                btnLoginSubmit.setDisable(false);
                showAlert(Alert.AlertType.ERROR, "Error de red", "No se pudo conectar con el servidor.");
            });
            return null;
        });
    }

    @FXML
    void handleVolverInicio(ActionEvent event) {
        viewRouter.showInicio();
    }

    private void showAlert(Alert.AlertType type, String title, String content) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
}

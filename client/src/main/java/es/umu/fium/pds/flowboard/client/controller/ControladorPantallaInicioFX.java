package es.umu.fium.pds.flowboard.client.controller;

import es.umu.fium.pds.flowboard.client.core.ViewRouter;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;

public class ControladorPantallaInicioFX {

    @FXML
    private Button btnLogin;

    @FXML
    private Button btnRegister;

    private final ViewRouter viewRouter;

    public ControladorPantallaInicioFX(ViewRouter viewRouter) {
        this.viewRouter = viewRouter;
    }

    @FXML
    void handleLoginAction(ActionEvent event) {
        viewRouter.showLogin();
    }

    @FXML
    void handleRegisterAction(ActionEvent event) {
        viewRouter.showRegistro();
    }
}

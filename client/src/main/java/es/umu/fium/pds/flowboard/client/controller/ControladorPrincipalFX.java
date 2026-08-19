package es.umu.fium.pds.flowboard.client.controller;

import es.umu.fium.pds.flowboard.client.core.Api.SessionManager;
import es.umu.fium.pds.flowboard.client.core.ViewRouter;
import es.umu.fium.pds.flowboard.client.model.Entities.Board;
import es.umu.fium.pds.flowboard.client.model.service.BoardService;
import es.umu.fium.pds.flowboard.client.model.service.ServiceFactory;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;
import javafx.scene.control.TextInputDialog;
import java.util.Optional;

import static es.umu.fium.pds.flowboard.client.controller.utils.AlertUtils.showAlert;

public class ControladorPrincipalFX {

    @FXML
    private Button btnCrearTablero;

    @FXML
    private Button btnUnirseTablero;

    @FXML
    private Button btnLogout;

    @FXML
    private FlowPane contenedorTableros;

    @FXML
    private ProgressIndicator progressIndicator;

    private final ViewRouter viewRouter;
    private final BoardService boardService;

    public ControladorPrincipalFX(ViewRouter viewRouter, BoardService boardService){
        this.viewRouter = viewRouter;
        this.boardService = boardService;
    }

    @FXML
    public void initialize() {
        cargarTableros();
    }

    private void cargarTableros() {
        progressIndicator.setVisible(true);
        contenedorTableros.getChildren().clear();

        boardService.getMyBoards()
            .thenAccept(boards -> {
                Platform.runLater(() -> {
                    for (Board board : boards) {
                        contenedorTableros.getChildren().add(crearTarjetaTablero(board));
                    }
                    progressIndicator.setVisible(false);
                });
            })
            .exceptionally(ex -> {
                Platform.runLater(() -> {
                    progressIndicator.setVisible(false);
                    showAlert(Alert.AlertType.ERROR, "Error al cargar tableros", ex.getMessage());
                });
                return null;
            });
    }

    private VBox crearTarjetaTablero(Board board) {
        VBox card = new VBox();
        card.setPrefSize(330, 180);
        card.setSpacing(10);
        card.setPadding(new Insets(20));

        //Estilos de las tarjetas
        String defaultStyle = "-fx-background-color: linear-gradient(to bottom right, #2c3e50, #34495e); " +
                              "-fx-background-radius: 15; " +
                              "-fx-border-color: rgba(255, 255, 255, 0.1); " +
                              "-fx-border-radius: 15; " +
                              "-fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.4), 10, 0, 0, 5); " +
                              "-fx-cursor: hand;";
        
        String hoverStyle = "-fx-background-color: linear-gradient(to bottom right, #34495e, #3d566e); " +
                            "-fx-background-radius: 15; " +
                            "-fx-border-color: rgba(255, 255, 255, 0.3); " +
                            "-fx-border-radius: 15; " +
                            "-fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.6), 15, 0, 0, 8); " +
                            "-fx-cursor: hand;";
        card.setStyle(defaultStyle);
        card.setOnMouseEntered(e -> card.setStyle(hoverStyle));
        card.setOnMouseExited(e -> card.setStyle(defaultStyle));

        //Título del tablero
        Label nameLabel = new Label(board.name());
        nameLabel.setStyle("-fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 20px; -fx-wrap-text: true;");
        javafx.scene.layout.HBox headerBox = new javafx.scene.layout.HBox(nameLabel);
        headerBox.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        javafx.scene.layout.HBox.setHgrow(nameLabel, javafx.scene.layout.Priority.ALWAYS);

        //Estado del tablero con color
        String estadoColor = "white";
        if ("ACTIVE".equalsIgnoreCase(board.state())) estadoColor = "#2ecc71"; //Verde
        else if ("LOCKED".equalsIgnoreCase(board.state())) estadoColor = "#e74c3c"; //Rojo
        Label stateLabel = new Label(board.state() != null ? board.state() : "Desconocido");
        stateLabel.setStyle("-fx-text-fill: " + estadoColor + "; -fx-font-size: 12px; -fx-font-weight: bold; -fx-background-color: rgba(0,0,0,0.2); -fx-padding: 3 8; -fx-background-radius: 10;");

        //Metadatos: listas, miembros, tags
        int numLists = board.lists() != null ? board.lists().size() : 0;
        int numMembers = board.members() != null ? board.members().size() : 0;
        int numTags = board.tags() != null ? board.tags().size() : 0;
        javafx.scene.layout.HBox statsBox = new javafx.scene.layout.HBox(15);
        statsBox.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

        Label listsLabel = new Label("Listas: " + numLists);
        listsLabel.setStyle("-fx-text-fill: #ecf0f1; -fx-font-size: 14px;");
        
        Label membersLabel = new Label("Miembros: " + numMembers);
        membersLabel.setStyle("-fx-text-fill: #ecf0f1; -fx-font-size: 14px;");

        Label tagsLabel = new Label("Etiquetas: " + numTags);
        tagsLabel.setStyle("-fx-text-fill: #ecf0f1; -fx-font-size: 14px;");
        statsBox.getChildren().addAll(listsLabel, membersLabel, tagsLabel);

        //Separador para dar aire
        javafx.scene.layout.Region spacer = new javafx.scene.layout.Region();
        javafx.scene.layout.VBox.setVgrow(spacer, javafx.scene.layout.Priority.ALWAYS);

        card.getChildren().addAll(headerBox, stateLabel, spacer, statsBox);
        
        //Acción al pulsar en el tablero concreto
        card.setOnMouseClicked(event -> {
            viewRouter.showBoard(board.id());
        });
        return card;
    }

    @FXML
    void handleCrearTablero(ActionEvent event) {
        viewRouter.showModalCrearTablero(() -> {
            //Acción a ejecutar si tiene éxito la creación del tablero dentro de la modal
            Platform.runLater(this::cargarTableros);
        });
    }

    @FXML
    void handleUnirseTablero(ActionEvent event) {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Unirse a tablero");
        dialog.setHeaderText("Introduce el código de invitación");
        dialog.setContentText("Código:");

        Optional<String> result = dialog.showAndWait();
        result.ifPresent(code -> {
            if (!code.isBlank()) {
                boardService.joinBoard(code)
                    .thenAccept(board -> {
                        Platform.runLater(() -> {
                            showAlert(Alert.AlertType.INFORMATION, "Éxito", "Te has unido al tablero '" + board.name() + "'.");
                            cargarTableros();
                        });
                    })
                    .exceptionally(ex -> {
                        Platform.runLater(() -> showAlert(Alert.AlertType.ERROR, "Error", "No se pudo unirte al tablero. Verifica el código."));
                        return null;
                    });
            }
        });
    }

    @FXML
    void handleLogout(ActionEvent event) {
        SessionManager.logout();
        viewRouter.showInicio();
    }
}

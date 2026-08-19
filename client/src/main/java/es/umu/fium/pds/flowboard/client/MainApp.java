package es.umu.fium.pds.flowboard.client;

import es.umu.fium.pds.flowboard.client.core.ViewRouter;
import es.umu.fium.pds.flowboard.client.model.service.ServiceFactory;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.stage.Stage;

public class MainApp extends Application {

    @Override
    public void start(Stage primaryStage) throws Exception {
        ViewRouter viewRouter = new ViewRouter(primaryStage);
        primaryStage.setMaximized(true);

        ServiceFactory.getAuthService().checkAutoLogin()
                .thenAccept(success -> {
                    Platform.runLater(() -> {
                        if (success) {
                            viewRouter.showPrincipal();
                        } else {
                            viewRouter.showInicio();
                        }
                    });
                })
                .exceptionally(ex -> {
                    Platform.runLater(viewRouter::showInicio);
                    return null;
                });
    }

    public static void main(String[] args) {
        launch(args);
    }
}

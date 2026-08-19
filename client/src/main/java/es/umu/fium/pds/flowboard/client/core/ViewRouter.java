package es.umu.fium.pds.flowboard.client.core;

import es.umu.fium.pds.flowboard.client.controller.*;
import es.umu.fium.pds.flowboard.client.controller.modal.*;
import es.umu.fium.pds.flowboard.client.model.service.BoardService;
import es.umu.fium.pds.flowboard.client.model.service.ServiceFactory;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.paint.Color;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

// Clase encargada de abstraer la lógica de navegación entre vistas y de inyectar dependencias
public class ViewRouter {
    private final Stage stage;

    public ViewRouter(Stage stage) {
        this.stage = stage;
    }

    public void showInicio() {
        loadScene("/es/umu/fium/pds/flowboard/client/view/Inicio.fxml", "FlowBoard - Inicio");
    }

    public void showLogin() {
        loadScene("/es/umu/fium/pds/flowboard/client/view/Login.fxml", "FlowBoard - Iniciar Sesión");
    }

    public void showRegistro() {
        loadScene("/es/umu/fium/pds/flowboard/client/view/Registro.fxml", "FlowBoard - Registro");
    }

    public void showVerificacion() {
        loadScene("/es/umu/fium/pds/flowboard/client/view/Verificacion.fxml", "FlowBoard - Verificación");
    }

    public void showEjemplo() {
        loadScene("/es/umu/fium/pds/flowboard/client/view/Ejemplo.fxml", "FlowBoard - Ejemplo");
    }

    public void showPrincipal() {
        loadScene("/es/umu/fium/pds/flowboard/client/view/Principal.fxml", "FlowBoard - Principal");
    }

    public void showBoard(String boardId) {
        loadScene("/es/umu/fium/pds/flowboard/client/view/Tablero.fxml", "FlowBoard - Tablero", boardId);
    }

    public void showModalCrearTablero(Runnable onSuccess) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/es/umu/fium/pds/flowboard/client/view/modales/ModalCrearTablero.fxml"));
            loader.setControllerFactory(type -> {
                if (type == ControladorModalTableroFX.class) {
                    ControladorModalTableroFX controller = new ControladorModalTableroFX(ServiceFactory.getBoardService());
                    controller.setOnSuccessCallback(onSuccess);
                    return controller;
                }
                try {
                    return type.getDeclaredConstructor().newInstance();
                } catch (Exception e) {
                    throw new RuntimeException("Error creando el controlador: " + type.getName(), e);
                }
            });
            Parent root = loader.load();
            showTransparentModal(root, "Nuevo Tablero");
        } catch (IOException e) {
            e.printStackTrace();
            System.err.println("No se pudo cargar la vista: ModalCrearTablero.fxml");
        }
    }

    public Optional<String> showModalTexto(String titulo, String prompt, String valorPorDefecto) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/es/umu/fium/pds/flowboard/client/view/modales/ModalTexto.fxml"));
            ControladorModalTextoFX controller = new ControladorModalTextoFX(titulo, prompt, valorPorDefecto);
            loader.setControllerFactory(type -> {
                if (type == ControladorModalTextoFX.class) {
                    return controller;
                }
                try {
                    return type.getDeclaredConstructor().newInstance();
                } catch (Exception e) {
                    throw new RuntimeException("Error creando el controlador: " + type.getName(), e);
                }
            });
            Parent root = loader.load();
            showTransparentModal(root, titulo == null ? "Entrada" : titulo);
            return controller.getResult();
        } catch (IOException e) {
            e.printStackTrace();
            System.err.println("No se pudo cargar la vista: ModalTexto.fxml");
            return Optional.empty();
        }
    }

    public boolean showModalConfirmacion(String titulo, String mensaje) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/es/umu/fium/pds/flowboard/client/view/modales/ModalConfirmacion.fxml"));
            ControladorModalConfirmacionFX controller = new ControladorModalConfirmacionFX(titulo, mensaje);
            loader.setControllerFactory(type -> {
                if (type == ControladorModalConfirmacionFX.class) {
                    return controller;
                }
                try {
                    return type.getDeclaredConstructor().newInstance();
                } catch (Exception e) {
                    throw new RuntimeException("Error creando el controlador: " + type.getName(), e);
                }
            });
            Parent root = loader.load();
            showTransparentModal(root, titulo == null ? "Confirmación" : titulo);
            return controller.isConfirmed();
        } catch (IOException e) {
            e.printStackTrace();
            System.err.println("No se pudo cargar la vista: ModalConfirmacion.fxml");
            return false;
        }
    }

    public Optional<ControladorModalCardFX.CardModalResult> showModalCard(ControladorModalCardFX.CardModalConfig config) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/es/umu/fium/pds/flowboard/client/view/modales/ModalCard.fxml"));
            ControladorModalCardFX controller = new ControladorModalCardFX(config);
            loader.setControllerFactory(type -> {
                if (type == ControladorModalCardFX.class) {
                    return controller;
                }
                try {
                    return type.getDeclaredConstructor().newInstance();
                } catch (Exception e) {
                    throw new RuntimeException("Error creando el controlador: " + type.getName(), e);
                }
            });
            Parent root = loader.load();
            showTransparentModal(root, config.title() == null ? "Tarjeta" : config.title());
            return controller.getResult();
        } catch (IOException e) {
            e.printStackTrace();
            System.err.println("No se pudo cargar la vista: ModalCard.fxml");
            return Optional.empty();
        }
    }

    public Optional<ControladorModalSubTaskFX.SubTaskModalResult> showModalSubTask(
            String title, String initialName, String initialDescription) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/es/umu/fium/pds/flowboard/client/view/modales/ModalSubTask.fxml"));
            ControladorModalSubTaskFX controller = new ControladorModalSubTaskFX(title, initialName, initialDescription);
            loader.setControllerFactory(type -> {
                if (type == ControladorModalSubTaskFX.class) {
                    return controller;
                }
                try {
                    return type.getDeclaredConstructor().newInstance();
                } catch (Exception e) {
                    throw new RuntimeException("Error creando el controlador: " + type.getName(), e);
                }
            });
            Parent root = loader.load();
            showTransparentModal(root, title == null ? "Subtarea" : title);
            return controller.getResult();
        } catch (IOException e) {
            e.printStackTrace();
            System.err.println("No se pudo cargar la vista: ModalSubTask.fxml");
            return Optional.empty();
        }
    }

    public Optional<ControladorModalListaFX.ListModalResult> showModalLista(
            String title, String initialName, Long initialMaxSize) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/es/umu/fium/pds/flowboard/client/view/modales/ModalLista.fxml"));
            ControladorModalListaFX controller = new ControladorModalListaFX(title, initialName, initialMaxSize);
            loader.setControllerFactory(type -> {
                if (type == ControladorModalListaFX.class) {
                    return controller;
                }
                try {
                    return type.getDeclaredConstructor().newInstance();
                } catch (Exception e) {
                    throw new RuntimeException("Error creando el controlador: " + type.getName(), e);
                }
            });
            Parent root = loader.load();
            showTransparentModal(root, title == null ? "Lista" : title);
            return controller.getResult();
        } catch (IOException e) {
            e.printStackTrace();
            System.err.println("No se pudo cargar la vista: ModalLista.fxml");
            return Optional.empty();
        }
    }

    public Optional<ControladorModalTagFX.TagModalResult> showModalTag(
            String titulo, String initialName, String initialColor, String acceptText) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/es/umu/fium/pds/flowboard/client/view/modales/ModalTag.fxml"));
            ControladorModalTagFX controller = new ControladorModalTagFX(titulo, initialName, initialColor, acceptText);
            loader.setControllerFactory(type -> {
                if (type == ControladorModalTagFX.class) {
                    return controller;
                }
                try {
                    return type.getDeclaredConstructor().newInstance();
                } catch (Exception e) {
                    throw new RuntimeException("Error creando el controlador: " + type.getName(), e);
                }
            });
            Parent root = loader.load();
            showTransparentModal(root, titulo == null ? "Etiqueta" : titulo);
            return controller.getResult();
        } catch (IOException e) {
            e.printStackTrace();
            System.err.println("No se pudo cargar la vista: ModalTag.fxml");
            return Optional.empty();
        }
    }

    public void showModalHistorial(String titulo, BoardService boardService, String boardId) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/es/umu/fium/pds/flowboard/client/view/modales/ModalHistorial.fxml"));
            ControladorModalHistorialFX controller = new ControladorModalHistorialFX(titulo, boardService, boardId);
            loader.setControllerFactory(type -> {
                if (type == ControladorModalHistorialFX.class) {
                    return controller;
                }
                try {
                    return type.getDeclaredConstructor().newInstance();
                } catch (Exception e) {
                    throw new RuntimeException("Error creando el controlador: " + type.getName(), e);
                }
            });
            Parent root = loader.load();
            showTransparentModal(root, titulo == null ? "Historial" : titulo);
        } catch (IOException e) {
            e.printStackTrace();
            System.err.println("No se pudo cargar la vista: ModalHistorial.fxml");
        }
    }

    public void showModalDetalleCard(
            BoardService boardService,
            String boardId,
            es.umu.fium.pds.flowboard.client.model.Entities.Card card,
            es.umu.fium.pds.flowboard.client.model.Entities.CardList sourceList,
            List<es.umu.fium.pds.flowboard.client.model.Entities.CardList> boardLists,
            List<es.umu.fium.pds.flowboard.client.model.Entities.Tag> boardTags,
            boolean boardLocked,
            ControladorModalDetalleCardFX.CardDetailCallback callback
    ) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/es/umu/fium/pds/flowboard/client/view/modales/ModalDetalleCard.fxml"));
            ControladorModalDetalleCardFX controller = new ControladorModalDetalleCardFX(
                    boardService, boardId, card, sourceList, boardLists, boardTags, boardLocked, callback);
            loader.setControllerFactory(type -> {
                if (type == ControladorModalDetalleCardFX.class) {
                    return controller;
                }
                try {
                    return type.getDeclaredConstructor().newInstance();
                } catch (Exception e) {
                    throw new RuntimeException("Error creando el controlador: " + type.getName(), e);
                }
            });
            Parent root = loader.load();
            showTransparentModal(root, "Detalle tarjeta");
        } catch (IOException e) {
            e.printStackTrace();
            System.err.println("No se pudo cargar la vista: ModalDetalleCard.fxml");
        }
    }

    public Optional<List<String>> showModalCardTags(String title, List<es.umu.fium.pds.flowboard.client.model.Entities.Tag> allTags, List<String> selectedTagIds) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/es/umu/fium/pds/flowboard/client/view/modales/ModalCardTags.fxml"));
            ControladorModalCardTagsFX controller = new ControladorModalCardTagsFX(title, allTags, selectedTagIds);
            loader.setControllerFactory(type -> {
                if (type == ControladorModalCardTagsFX.class) {
                    return controller;
                }
                try {
                    return type.getDeclaredConstructor().newInstance();
                } catch (Exception e) {
                    throw new RuntimeException("Error creando el controlador: " + type.getName(), e);
                }
            });
            Parent root = loader.load();
            showTransparentModal(root, title == null ? "Etiquetas" : title);
            return controller.getResult();
        } catch (IOException e) {
            e.printStackTrace();
            System.err.println("No se pudo cargar la vista: ModalCardTags.fxml");
            return Optional.empty();
        }
    }

    private void showTransparentModal(Parent root, String title) {
        Stage modalStage = new Stage();
        modalStage.initModality(Modality.APPLICATION_MODAL);
        modalStage.initOwner(this.stage);
        modalStage.initStyle(StageStyle.TRANSPARENT);
        modalStage.setTitle(title);
        Scene scene = new Scene(root);
        scene.setFill(Color.TRANSPARENT);
        modalStage.setScene(scene);
        modalStage.showAndWait();
    }

    private void loadScene(String fxmlPath, String title, Object... args) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlPath));
            loader.setControllerFactory(type -> {
                if (type == ControladorPantallaInicioFX.class) {
                    return new ControladorPantallaInicioFX(this);
                } else if (type == ControladorPantallaLoginFX.class) {
                    return new ControladorPantallaLoginFX(ServiceFactory.getAuthService(), this);
                } else if (type == ControladorPantallaRegistroFX.class) {
                    return new ControladorPantallaRegistroFX(ServiceFactory.getAuthService(), this);
                } else if (type == ControladorPantallaVerificacionFX.class) {
                    return new ControladorPantallaVerificacionFX(ServiceFactory.getAuthService(), this);
                } else if (type == ControladorPrincipalFX.class) {
                    return new ControladorPrincipalFX(this, ServiceFactory.getBoardService());
                } else if (type == ControladorTableroFX.class) {
                    return new ControladorTableroFX(this, ServiceFactory.getBoardService(), args[0]);
                }
                try {
                    return type.getDeclaredConstructor().newInstance();
                } catch (Exception e) {
                    throw new RuntimeException("Error creando el controlador: " + type.getName(), e);
                }
            });
            Parent root = loader.load();
            Scene scene = stage.getScene();
            if (scene == null) {
                scene = new Scene(root);
                stage.setScene(scene);
            } else {
                scene.setRoot(root);
            }
            stage.setTitle(title);
            stage.show();
        } catch (IOException e) {
            e.printStackTrace();
            System.err.println("No se pudo cargar la vista: " + fxmlPath);
        }
    }
}

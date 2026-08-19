package es.umu.fium.pds.flowboard.client.controller.modal;

import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.stage.Window;

public final class ModalStyleUtils {

    private static final String COMBO_STYLE = """
            -fx-background-color: rgba(255,255,255,0.08);
            -fx-background-radius: 14;
            -fx-border-color: #3a4a5c;
            -fx-border-radius: 14;
            -fx-text-fill: #ecf0f1;
            -fx-prompt-text-fill: #95a5a6;
            -fx-padding: 5 10 5 10;
            """;

    private static final String CELL_BASE = """
            -fx-background-color: #1b2632;
            -fx-background-radius: 10;
            -fx-background-insets: 2 6 2 6;
            -fx-text-fill: #ecf0f1;
            -fx-font-size: 12px;
            -fx-padding: 7 10 7 10;
            """;

    private static final String CELL_HOVER = """
            -fx-background-color: rgba(106,17,203,0.45);
            -fx-background-radius: 10;
            -fx-background-insets: 2 6 2 6;
            -fx-text-fill: white;
            -fx-font-size: 12px;
            -fx-padding: 7 10 7 10;
            """;

    private static final String CELL_SELECTED = """
            -fx-background-color: linear-gradient(to right, #6a11cb, #2575fc);
            -fx-background-radius: 10;
            -fx-background-insets: 2 6 2 6;
            -fx-text-fill: white;
            -fx-font-weight: bold;
            -fx-font-size: 12px;
            -fx-padding: 7 10 7 10;
            """;

    private static final String LIST_VIEW_POPUP_STYLE = """
            -fx-background-color: #1b2632;
            -fx-control-inner-background: #1b2632;
            -fx-background-insets: 0;
            -fx-background-radius: 12;
            -fx-border-color: #3a4a5c;
            -fx-border-radius: 12;
            """;

    private ModalStyleUtils() {
        // Utils class
    }

    public static <T> void styleComboBox(ComboBox<T> comboBox) {
        if (comboBox == null) return;

        comboBox.setStyle(COMBO_STYLE);
        comboBox.setVisibleRowCount(9);

        // Listeners for dropdown popup styling
        comboBox.setOnShowing(event -> styleComboPopupAsync(comboBox));
        comboBox.showingProperty().addListener((obs, oldV, showing) -> {
            if (Boolean.TRUE.equals(showing)) styleComboPopupAsync(comboBox);
        });

        comboBox.setButtonCell(createButtonCell());
        comboBox.setCellFactory(cb -> createDropdownCell());
    }

    private static <T> ListCell<T> createButtonCell() {
        return new ListCell<>() {
            @Override
            protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);
                setText((empty || item == null) ? "" : String.valueOf(item));
                setStyle(CELL_BASE);
            }
        };
    }

    private static <T> ListCell<T> createDropdownCell() {
        return new ListCell<>() {
            @Override
            protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);

                if (empty || item == null) {
                    setText(null);
                    setStyle("-fx-background-color: #1b2632; -fx-background-radius: 10; -fx-background-insets: 2 6 2 6;");
                    return;
                }

                setText(String.valueOf(item));
                updateCellState(this);

                hoverProperty().addListener((obs, oldV, hover) -> updateCellState(this));
                selectedProperty().addListener((obs, oldV, selected) -> updateCellState(this));
            }
        };
    }

    private static <T> void updateCellState(ListCell<T> cell) {
        if (cell.isSelected()) {
            cell.setStyle(CELL_SELECTED);
        } else if (cell.isHover()) {
            cell.setStyle(CELL_HOVER);
        } else {
            cell.setStyle(CELL_BASE);
        }
    }

    private static <T> void styleComboPopupAsync(ComboBox<T> comboBox) {
        // Double runLater ensures CSS is applied after scene graph is fully updated
        Platform.runLater(() -> {
            applyPopupStyles(comboBox);
            Platform.runLater(() -> applyPopupStyles(comboBox));
        });
    }

    private static <T> void applyPopupStyles(ComboBox<T> comboBox) {
        applyStylesToNodes(comboBox.lookupAll(".list-view"));

        for (Window window : Window.getWindows()) {
            if (isWindowValid(window)) {
                applyStylesToNodes(window.getScene().getRoot().lookupAll(".list-view"));
            }
        }
    }

    private static boolean isWindowValid(Window window) {
        return window.isShowing() && window.getScene() != null && window.getScene().getRoot() != null;
    }

    private static void applyStylesToNodes(Iterable<Node> nodes) {
        for (Node node : nodes) {
            if (node instanceof ListView<?> listView) {
                applyListViewPopupStyle(listView);
            }
        }
    }

    private static void applyListViewPopupStyle(ListView<?> listView) {
        listView.setStyle(LIST_VIEW_POPUP_STYLE);

        applyStyleToSubNodes(listView, ".virtual-flow, .clipped-container, .sheet, .viewport",
                "-fx-background-color: #1b2632;");

        applyStyleToSubNodes(listView, ".scroll-bar:vertical",
                "-fx-background-color: rgba(255,255,255,0.10); -fx-background-radius: 8; -fx-pref-width: 12;");

        applyStyleToSubNodes(listView, ".scroll-bar:vertical .thumb",
                "-fx-background-color: linear-gradient(to bottom, #6a11cb, #2575fc); -fx-background-radius: 8;");

        applyStyleToSubNodes(listView, ".scroll-bar:vertical .track",
                "-fx-background-color: rgba(255,255,255,0.10); -fx-background-radius: 8;");

        applyStyleToSubNodes(listView, ".increment-button, .decrement-button, .corner",
                "-fx-background-color: transparent; -fx-padding: 0;");
    }

    private static void applyStyleToSubNodes(ListView<?> listView, String selector, String style) {
        listView.lookupAll(selector).forEach(n -> n.setStyle(style));
    }
}
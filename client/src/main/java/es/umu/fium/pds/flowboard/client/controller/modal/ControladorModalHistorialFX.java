package es.umu.fium.pds.flowboard.client.controller.modal;

import es.umu.fium.pds.flowboard.client.model.Entities.HistoryEntry;
import es.umu.fium.pds.flowboard.client.model.Entities.HistoryPageResponse;
import es.umu.fium.pds.flowboard.client.model.service.BoardService;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class ControladorModalHistorialFX {

    private static final int PAGE_SIZE = 25;
    private static final String SORT_FIELD = "occurredAt";
    private static final String SORT_DESC = "desc";
    private static final String SORT_ASC = "asc";
    private static final String DATE_FORMAT = "dd/MM/yyyy HH:mm:ss";

    @FXML
    private Label lblTitulo;
    @FXML
    private Label lblTotal;
    @FXML
    private Label lblPagina;
    @FXML
    private Label lblMostrando;
    @FXML
    private ComboBox<String> cmbOrden;
    @FXML
    private ScrollPane scrollHistorialCompleto;
    @FXML
    private VBox contenedorHistorialCompleto;
    @FXML
    private Button btnFirst;
    @FXML
    private Button btnPrev;
    @FXML
    private Button btnNext;
    @FXML
    private Button btnLast;
    @FXML
    private Button btnCerrar;

    private final String titulo;
    private final BoardService boardService;
    private final String boardId;

    private List<HistoryEntry> currentItems = List.of();
    private int currentPage = 0;
    private int totalPages = 1;
    private long totalElements = 0;
    private boolean loading = false;
    private String currentSortDir = SORT_DESC;

    public ControladorModalHistorialFX(String titulo, BoardService boardService, String boardId) {
        this.titulo = titulo;
        this.boardService = boardService;
        this.boardId = boardId;
    }

    @FXML
    public void initialize() {
        setupTitle();
        initOrderSelector();
        loadPage(0);
        styleVerticalScrollPane(scrollHistorialCompleto);
    }

    private void setupTitle() {
        lblTitulo.setText(titulo == null || titulo.isBlank() ? "Historial completo" : titulo);
    }

    private void initOrderSelector() {
        if (cmbOrden == null) return;

        cmbOrden.getItems().setAll("Mas reciente primero", "Mas antiguo primero");
        cmbOrden.setValue("Mas reciente primero");
        ModalStyleUtils.styleComboBox(cmbOrden);

        cmbOrden.valueProperty().addListener((obs, oldV, newV) -> handleSortChange(newV));
    }

    private void handleSortChange(String newSortValue) {
        String nextSort = "Mas antiguo primero".equals(newSortValue) ? SORT_ASC : SORT_DESC;
        if (!nextSort.equals(currentSortDir) && !loading) {
            currentSortDir = nextSort;
            loadPage(0);
        }
    }

    @FXML
    void handleCerrar() {
        Stage stage = (Stage) btnCerrar.getScene().getWindow();
        stage.close();
    }

    @FXML
    void handleFirstPage() {
        if (!loading) loadPage(0);
    }

    @FXML
    void handlePrevPage() {
        if (!loading && currentPage > 0) loadPage(currentPage - 1);
    }

    @FXML
    void handleNextPage() {
        if (!loading && currentPage + 1 < totalPages) loadPage(currentPage + 1);
    }

    @FXML
    void handleLastPage() {
        if (!loading) loadPage(Math.max(totalPages - 1, 0));
    }

    private void loadPage(int page) {
        loading = true;
        updatePagerButtons();

        boardService.getBoardHistoryPage(boardId, page, PAGE_SIZE, SORT_FIELD, currentSortDir)
                .thenAccept(this::handlePageSuccess)
                .exceptionally(this::handlePageError);
    }

    private void handlePageSuccess(HistoryPageResponse response) {
        Platform.runLater(() -> {
            HistoryPageResponse safeResponse = (response != null) ? response : createEmptyResponse();
            currentItems = safeResponse.items() == null ? List.of() : safeResponse.items();
            currentPage = Math.max(safeResponse.page(), 0);
            totalPages = Math.max(safeResponse.totalPages(), 1);
            totalElements = Math.max(safeResponse.totalElements(), 0);

            renderCurrentPage();
            loading = false;
            updatePagerButtons();
        });
    }

    private Void handlePageError(Throwable ex) {
        Platform.runLater(() -> {
            loading = false;
            resetState();
            renderError();
            updatePagerButtons();
        });
        return null;
    }

    private HistoryPageResponse createEmptyResponse() {
        return new HistoryPageResponse(List.of(), 0, PAGE_SIZE, 0, 1, SORT_FIELD + ": " + currentSortDir.toUpperCase());
    }

    private void resetState() {
        currentItems = List.of();
        totalElements = 0;
        totalPages = 1;
        currentPage = 0;
    }

    private void renderCurrentPage() {
        contenedorHistorialCompleto.getChildren().clear();
        lblTotal.setText("Total: " + totalElements + " eventos");
        lblPagina.setText("Pagina " + (currentPage + 1) + " de " + totalPages);

        if (currentItems.isEmpty()) {
            renderEmptyState();
            return;
        }

        updateShowingLabel();
        currentItems.forEach(h -> contenedorHistorialCompleto.getChildren().add(buildRow(h)));
    }

    private void renderEmptyState() {
        Label empty = new Label("Sin historial");
        empty.setStyle("-fx-text-fill: #95a5a6; -fx-font-size: 13px;");
        contenedorHistorialCompleto.getChildren().add(empty);
        lblMostrando.setText("Mostrando 0-0 de " + totalElements);
    }

    private void updateShowingLabel() {
        int showingFrom = currentPage * PAGE_SIZE + 1;
        int showingTo = Math.min(showingFrom + currentItems.size() - 1, (int) totalElements);
        lblMostrando.setText("Mostrando " + showingFrom + "-" + showingTo + " de " + totalElements);
    }

    private void renderError() {
        contenedorHistorialCompleto.getChildren().clear();
        Label error = new Label("Error cargando historial");
        error.setStyle("-fx-text-fill: #e67e22; -fx-font-size: 13px;");

        contenedorHistorialCompleto.getChildren().add(error);
        lblTotal.setText("Total: 0 eventos");
        lblPagina.setText("Pagina 1 de 1");
        lblMostrando.setText("Mostrando 0-0 de 0");
    }

    private VBox buildRow(HistoryEntry entry) {
        HBox top = buildRowHeader(entry);
        Label desc = buildRowDescription(entry);
        Label date = buildRowDate(entry);

        VBox row = new VBox(5, top, desc, date);
        row.setStyle("-fx-background-color: rgba(255,255,255,0.06); -fx-background-radius: 8; -fx-padding: 8 10;");
        return row;
    }

    private HBox buildRowHeader(HistoryEntry h) {
        Label type = new Label(h.eventType() == null ? "EVENT" : h.eventType());
        type.setStyle("-fx-text-fill: #8fd3ff; -fx-font-size: 11px; -fx-font-weight: bold;");

        Label actor = new Label("by " + resolveActor(h));
        actor.setStyle("-fx-text-fill: #f1c40f; -fx-font-size: 11px; -fx-font-weight: bold; " +
                "-fx-background-color: rgba(0,0,0,0.25); -fx-padding: 2 7; -fx-background-radius: 10;");

        String tooltipText = buildActorTooltip(h);
        if (!tooltipText.isBlank()) {
            actor.setTooltip(new Tooltip(tooltipText));
        }

        HBox top = new HBox(7, type, actor);
        top.setAlignment(Pos.CENTER_LEFT);
        return top;
    }

    private Label buildRowDescription(HistoryEntry h) {
        Label desc = new Label(h.description() == null || h.description().isBlank() ? "(sin descripcion)" : h.description());
        desc.setWrapText(true);
        desc.setStyle("-fx-text-fill: #ecf0f1; -fx-font-size: 13px;");
        return desc;
    }

    private Label buildRowDate(HistoryEntry h) {
        Label date = new Label(formatHistoryDateFull(h.occurredAt()));
        date.setStyle("-fx-text-fill: #95a5a6; -fx-font-size: 11px;");
        return date;
    }

    private void updatePagerButtons() {
        boolean firstPage = currentPage <= 0;
        boolean lastPage = currentPage >= totalPages - 1 || totalElements == 0;

        btnFirst.setDisable(loading || firstPage);
        btnPrev.setDisable(loading || firstPage);
        btnNext.setDisable(loading || lastPage);
        btnLast.setDisable(loading || lastPage);
    }

    private String resolveActor(HistoryEntry h) {
        if (h == null) return "system";
        if (isValidString(h.executedByEmail())) return h.executedByEmail();
        if (isValidString(h.executedByName())) return h.executedByName();
        if (isValidString(h.executedById())) return shortId(h.executedById());
        return "system";
    }

    private String buildActorTooltip(HistoryEntry h) {
        if (h == null) return "";
        StringBuilder sb = new StringBuilder();

        if (isValidString(h.executedByName())) sb.append("Name: ").append(h.executedByName()).append("\n");
        if (isValidString(h.executedByEmail())) sb.append("Email: ").append(h.executedByEmail()).append("\n");
        if (isValidString(h.executedById())) sb.append("Id: ").append(h.executedById());

        return sb.toString().trim();
    }

    private boolean isValidString(String str) {
        return str != null && !str.isBlank();
    }

    private String shortId(String id) {
        if (id == null) return "-";
        return id.length() <= 8 ? id : id.substring(0, 8) + "...";
    }

    private String formatHistoryDateFull(String raw) {
        if (!isValidString(raw)) return "-";
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern(DATE_FORMAT);

        try {
            return LocalDateTime.parse(raw).format(formatter);
        } catch (Exception ignored) {
        }

        try {
            return OffsetDateTime.parse(raw).format(formatter);
        } catch (Exception ignored) {
        }

        return raw;
    }

    private void styleVerticalScrollPane(ScrollPane sp) {
        if (sp == null) return;
        Platform.runLater(() -> Platform.runLater(() -> {
            if (sp.getScene() == null) return;

            sp.applyCss();
            sp.layout();
            sp.setStyle("-fx-background: transparent; -fx-background-color: transparent;");

            applyStyleToScrollPaneNodes(sp, ".viewport", "-fx-background-color: transparent;");
            applyStyleToScrollPaneNodes(sp, ".scroll-bar:vertical", "-fx-background-color: rgba(255,255,255,0.10); -fx-background-radius: 8; -fx-padding: 2;");
            applyStyleToScrollPaneNodes(sp, ".scroll-bar:vertical .thumb", "-fx-background-color: linear-gradient(to bottom, #6a11cb, #2575fc); -fx-background-radius: 8;");
            applyStyleToScrollPaneNodes(sp, ".scroll-bar:vertical .track", "-fx-background-color: rgba(255,255,255,0.10); -fx-background-radius: 8;");
            applyStyleToScrollPaneNodes(sp, ".increment-button, .decrement-button", "-fx-background-color: transparent; -fx-padding: 0;");
        }));
    }

    private void applyStyleToScrollPaneNodes(ScrollPane sp, String selector, String style) {
        sp.lookupAll(selector).forEach(n -> n.setStyle(style));
    }
}
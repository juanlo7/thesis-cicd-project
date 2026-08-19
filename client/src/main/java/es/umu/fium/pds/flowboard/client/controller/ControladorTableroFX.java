package es.umu.fium.pds.flowboard.client.controller;

import es.umu.fium.pds.flowboard.client.core.Api.SessionManager;
import es.umu.fium.pds.flowboard.client.core.ViewRouter;
import es.umu.fium.pds.flowboard.client.controller.modal.ModalStyleUtils;
import es.umu.fium.pds.flowboard.client.model.Entities.*;
import es.umu.fium.pds.flowboard.client.controller.modal.ControladorModalCardFX;
import es.umu.fium.pds.flowboard.client.controller.modal.ControladorModalDetalleCardFX;
import es.umu.fium.pds.flowboard.client.model.dto.CreateSubTaskRequest;
import es.umu.fium.pds.flowboard.client.model.service.BoardService;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Side;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.Dragboard;
import javafx.scene.input.TransferMode;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

import static es.umu.fium.pds.flowboard.client.controller.utils.AlertUtils.showAlert;

public class ControladorTableroFX {

    // Estilos reutilizables

    private static final String STYLE_CARD_NORMAL = """
            -fx-background-color: linear-gradient(to bottom right, #2c3e50, #34495e);
            -fx-background-radius: 10;
            -fx-padding: 8;
            """;

    private static final String STYLE_CARD_HOVER = """
            -fx-background-color: linear-gradient(to bottom right, #34495e, #3d566e);
            -fx-background-radius: 10;
            -fx-padding: 8;
            """;

    private static final String STYLE_MINI_BUTTON = """
            -fx-background-color: transparent;
            -fx-border-color: #95a5a6;
            -fx-border-radius: 12;
            -fx-text-fill: #ecf0f1;
            -fx-cursor: hand;
            -fx-font-size: 10;
            """;

    private static final String STYLE_MINI_BUTTON_DANGER = """
            -fx-background-color: transparent;
            -fx-border-color: #e74c3c;
            -fx-border-radius: 12;
            -fx-text-fill: #e74c3c;
            -fx-cursor: hand;
            -fx-font-size: 10;
            """;

    private static final String STYLE_LIST_COLUMN = """
            -fx-background-color: rgba(255,255,255,0.07);
            -fx-background-radius: 12;
            -fx-padding: 10;
            """;

    private static final String STYLE_ADD_CARD_BUTTON = """
            -fx-background-color: linear-gradient(to right, #6a11cb, #2575fc);
            -fx-text-fill: white;
            -fx-font-weight: bold;
            -fx-background-radius: 14;
            -fx-cursor: hand;
            -fx-padding: 6 12;
            """;

    private static final String STYLE_MEMBER_ROW = """
            -fx-background-color: rgba(255,255,255,0.06);
            -fx-background-radius: 8;
            -fx-padding: 6 8;
            """;

    private static final String STYLE_TAG_ROW = """
            -fx-background-color: rgba(255,255,255,0.06);
            -fx-background-radius: 10;
            -fx-padding: 8 10;
            """;

    private static final String STYLE_CONTEXT_MENU = """
            -fx-background-color: #111b24;
            -fx-background-radius: 12;
            -fx-border-color: #3a4a5c;
            -fx-border-radius: 12;
            -fx-padding: 8;
            -fx-selection-bar: transparent;
            -fx-selection-bar-non-focused: transparent;
            -fx-focus-color: transparent;
            -fx-faint-focus-color: transparent;
            """;

    // Campos FXML

    @FXML
    private Label lblNombreTablero;
    @FXML
    private Label lblEstadoTablero;
    @FXML
    private Button btnNuevaLista;
    @FXML
    private HBox contenedorListas;
    @FXML
    private ComboBox<String> cmbFiltroTags;
    @FXML
    private ScrollPane scrollTags;
    @FXML
    private VBox contenedorTags;
    @FXML
    private Button btnInvitar;
    @FXML
    private Button btnGestionMiembros;
    @FXML
    private VBox contenedorMiembros;
    @FXML
    private Button btnLockUnlock;
    @FXML
    private ScrollPane scrollListas;
    @FXML
    private SplitPane splitMain;
    @FXML
    private ScrollPane scrollHistorial;
    @FXML
    private VBox contenedorHistorial;

    // Estado

    private final ViewRouter viewRouter;
    private final BoardService boardService;
    private final String boardId;
    private Board currentBoard;
    private String selectedTagIdFilter;
    private Map<String, List<Card>> filteredCardsByList = Map.of();
    private boolean suppressTagFilterEvent = false;
    private List<HistoryEntry> historyCache = List.of();
    private boolean historyLoaded = false;
    private static final int HISTORY_PREVIEW_LIMIT = 6;

    // Constructor e inicialización

    public ControladorTableroFX(ViewRouter viewRouter, BoardService boardService, Object boardId) {
        this.viewRouter = viewRouter;
        this.boardService = boardService;
        this.boardId = (String) boardId;
    }

    @FXML
    public void initialize() {
        ControladorModalDetalleCardFX.initRouterBridge(
                viewRouter::showModalCard,
                viewRouter::showModalConfirmacion,
                viewRouter::showModalCardTags,
                viewRouter::showModalSubTask
        );
        ModalStyleUtils.styleComboBox(cmbFiltroTags);
        applyInputTheme();
        cmbFiltroTags.setOnAction(e -> onFiltroTagChanged());
        applyBoardScrollStyles();
        styleVerticalScrollPane(scrollTags);
        styleVerticalScrollPane(scrollHistorial);
        cargarTablero();
    }

    // Carga y renderizado principal

    private void cargarTablero() {
        boardService.getBoardById(boardId)
                .thenAccept(board -> Platform.runLater(() -> {
                    currentBoard = board;
                    invalidateHistoryCache();
                    if (selectedTagIdFilter == null) {
                        filteredCardsByList = Map.of();
                        renderBoard();
                    } else {
                        cargarTarjetasFiltradasPorTag();
                    }
                }))
                .exceptionally(ex -> {
                    Platform.runLater(() ->
                            showAlert(Alert.AlertType.ERROR, "Error al cargar tablero", errorMsg(ex)));
                    return null;
                });
    }

    private void renderBoard() {
        if (currentBoard == null) return;
        lblNombreTablero.setText(currentBoard.name());
        renderEstado(currentBoard.state());
        renderMiembros(currentBoard.members());
        renderTagsPanel(currentBoard.tags());
        renderFiltroTags(currentBoard.tags());
        renderListas(currentBoard.lists());
        renderHistorial();
        applyInputTheme();
        styleVerticalScrollPane(scrollTags);
        applySplitPaneStyles();
        styleVerticalScrollPane(scrollHistorial);
    }

    // Llamado tras cualquier operación que modifica el tablero
    private void onBoardUpdated(Board board) {
        Platform.runLater(() -> {
            currentBoard = board;
            invalidateHistoryCache();
            if (selectedTagIdFilter == null) {
                filteredCardsByList = Map.of();
                renderBoard();
                applyBoardScrollStyles();
                applySplitPaneStyles();
                styleVerticalScrollPane(scrollHistorial);
            } else {
                cargarTarjetasFiltradasPorTag();
            }
        });
    }

    // Render: cabecera del tablero

    private void renderEstado(String state) {
        boolean locked = "LOCKED".equalsIgnoreCase(state);
        String color = locked ? "#e74c3c"
                : "ACTIVE".equalsIgnoreCase(state) ? "#2ecc71"
                  : "#95a5a6";

        lblEstadoTablero.setText(state == null ? "UNKNOWN" : state);
        lblEstadoTablero.setStyle(
                "-fx-text-fill: " + color + "; -fx-font-size: 12px; -fx-font-weight: bold; " +
                        "-fx-background-color: rgba(0,0,0,0.2); -fx-padding: 4 9 4 9; -fx-background-radius: 12;");

        if (btnLockUnlock != null) btnLockUnlock.setText(locked ? "Desbloquear" : "Bloquear");
        if (btnNuevaLista != null) btnNuevaLista.setDisable(locked);
    }

    // Render: panel lateral

    private void renderMiembros(List<Member> members) {
        contenedorMiembros.getChildren().clear();
        boolean amIOwner = false;
        String myEmail = SessionManager.getUserEmail();
        
        if (members != null) {
            for (Member m : members) {
                if ("OWNER".equalsIgnoreCase(m.role()) && m.email() != null && m.email().equals(myEmail)) {
                    amIOwner = true;
                    break;
                }
            }
        }
        
        if (btnGestionMiembros != null) {
            btnGestionMiembros.setDisable(!amIOwner);
            if (!amIOwner) {
                btnGestionMiembros.setTooltip(new Tooltip("Solo el owner puede gestionar los miembros."));
            } else {
                btnGestionMiembros.setTooltip(null);
            }
        }

        if (members == null || members.isEmpty()) {
            contenedorMiembros.getChildren().add(emptyLabel("No hay miembros"));
            return;
        }
        for (Member m : members) {
            String displayName = (m.name() != null && !m.name().isBlank()) ? m.name() : shortId(m.userId());
            Label idLabel = styledLabel(displayName, "-fx-text-fill: #ecf0f1; -fx-font-size: 12px;");
            Label roleLabel = styledLabel(m.role(),
                    "-fx-text-fill: #3498db; -fx-font-size: 11px; -fx-font-weight: bold; " +
                            "-fx-background-color: rgba(0,0,0,0.2); -fx-padding: 2 6; -fx-background-radius: 10;");
            contenedorMiembros.getChildren().add(hboxRow(STYLE_MEMBER_ROW, idLabel, spacer(), roleLabel));
        }
    }

    private void renderTagsPanel(List<Tag> tags) {
        contenedorTags.getChildren().clear();
        if (tags == null || tags.isEmpty()) {
            contenedorTags.getChildren().add(emptyLabel("Sin etiquetas"));
            return;
        }
        for (Tag tag : tags) {
            String color = safeColor(tag.colorHex());
            String textColor = bestContrastingTextColor(color);
            Label nameChip = styledLabel(tag.name(),
                    "-fx-text-fill: " + textColor + "; -fx-font-size: 12px; -fx-font-weight: bold; " +
                            "-fx-background-color: " + color + "; -fx-padding: 4 10; -fx-background-radius: 12;");
            Button modify = miniButton("Modificar");
            modify.setOnAction(e -> handleModificarEtiqueta(tag));
            Button remove = miniDangerButton("Eliminar");
            remove.setOnAction(e -> handleEliminarEtiqueta(tag));
            contenedorTags.getChildren().add(hboxRow(STYLE_TAG_ROW, nameChip, spacer(), modify, remove));
        }
    }

    private void renderFiltroTags(List<Tag> tags) {
        suppressTagFilterEvent = true;
        String current = cmbFiltroTags.getValue();
        cmbFiltroTags.getItems().clear();
        cmbFiltroTags.getItems().add("Todas");
        if (tags != null) tags.forEach(t -> cmbFiltroTags.getItems().add(t.name()));

        if (current != null && cmbFiltroTags.getItems().contains(current)) {
            cmbFiltroTags.setValue(current);
        } else {
            cmbFiltroTags.setValue("Todas");
            selectedTagIdFilter = null;
        }
        suppressTagFilterEvent = false;
    }

    // Render: listas y tarjetas

    private void renderListas(List<CardList> lists) {
        contenedorListas.getChildren().clear();
        if (lists == null || lists.isEmpty()) {
            contenedorListas.getChildren().add(
                    styledLabel("Este tablero no tiene listas", "-fx-text-fill: #bdc3c7;"));
            return;
        }
        lists.stream()
                .map(this::createListColumn)
                .forEach(contenedorListas.getChildren()::add);
    }

    private VBox createListColumn(CardList list) {
        boolean locked = isBoardLocked();

        Button left = buildMoveListButton("←", "Mover a la izquierda", locked || isFirstList(list),
                () -> moveListByDelta(list, -1));
        Button right = buildMoveListButton("→", "Mover a la derecha", locked || isLastList(list),
                () -> moveListByDelta(list, +1));
        Button menuBtn = miniButton("⋯");
        menuBtn.setTooltip(new Tooltip("Acciones de lista"));
        menuBtn.setOnAction(e -> showListActionsMenu(menuBtn, list));

        Label title = styledLabel(list.title(),
                "-fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 14px;");
        Label typeTag = styledLabel(list.undroppable() ? "DONE" : "LIST",
                "-fx-text-fill: " + (list.undroppable() ? "#2ecc71" : "#95a5a6") +
                        "; -fx-font-size: 10px; -fx-font-weight: bold; " +
                        "-fx-background-color: rgba(0,0,0,0.2); -fx-padding: 2 6; -fx-background-radius: 10;");
        HBox header = hboxRow(null, title, typeTag, spacer(), left, right, menuBtn);

        int cardCount = list.cards() == null ? 0 : list.cards().size();
        String maxStr = list.maxSize() == null ? "-" : String.valueOf(list.maxSize());
        Label summary = styledLabel(
                "Tarjetas: " + cardCount + " · Max: " + maxStr,
                "-fx-text-fill: #bdc3c7; -fx-font-size: 11px;");

        VBox cardsBox = buildCardsBox(list);
        ScrollPane cardsScroll = buildCardsScroll(cardsBox);

        Button addCard = new Button("+ Card");
        addCard.setStyle(STYLE_ADD_CARD_BUTTON);
        addCard.setDisable(locked);
        addCard.setTooltip(new Tooltip(locked ? "Tablero bloqueado" : "Nueva tarjeta"));
        addCard.setOnAction(e -> handleNuevaTaskCard(list));

        VBox column = new VBox(8);
        column.setPrefWidth(300);
        column.setMinWidth(280);
        column.setMaxWidth(320);
        column.setMinHeight(680);
        column.setPrefHeight(Region.USE_COMPUTED_SIZE);
        column.setMaxHeight(Double.MAX_VALUE);
        VBox.setVgrow(column, Priority.ALWAYS);
        column.setStyle(STYLE_LIST_COLUMN);
        column.getChildren().addAll(header, summary, cardsScroll, addCard);
        
        prepareDnDDropTarget(column, list.id());
        
        return column;
    }

    private Button buildMoveListButton(String text, String tooltip, boolean disabled, Runnable action) {
        Button btn = miniButton(text);
        btn.setTooltip(new Tooltip(tooltip));
        btn.setDisable(disabled);
        btn.setOnAction(e -> action.run());
        return btn;
    }

    private VBox buildCardsBox(CardList list) {
        VBox cardsBox = new VBox(8);
        cardsBox.setPadding(new Insets(4, 0, 0, 0));
        cardsBox.setFillWidth(true);

        List<Card> visibleCards = getVisibleCardsForList(list);
        if (visibleCards == null || visibleCards.isEmpty()) {
            cardsBox.getChildren().add(
                    styledLabel("Sin tarjetas", "-fx-text-fill: #95a5a6; -fx-font-size: 12px;"));
        } else {
            for (Card card : visibleCards) {
                VBox cardNode = createCardNode(card, list.id());
                cardNode.setMaxWidth(Double.MAX_VALUE);
                cardNode.prefWidthProperty().bind(cardsBox.widthProperty().subtract(6));
                cardsBox.getChildren().add(cardNode);
            }
        }
        return cardsBox;
    }

    private ScrollPane buildCardsScroll(VBox cardsBox) {
        ScrollPane scroll = new ScrollPane(cardsBox);
        scroll.setFitToWidth(true);
        scroll.setFitToHeight(false);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        scroll.setMinViewportHeight(420);
        scroll.setPrefViewportHeight(560);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        styleVerticalScrollPane(scroll);
        return scroll;
    }

    private VBox createCardNode(Card card, String listId) {
        Label name = styledLabel(card.name(),
                "-fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 13px;");
        name.setWrapText(true);
        Label typeChip = styledLabel(card.type(),
                "-fx-text-fill: #f1c40f; -fx-font-size: 10px; -fx-font-weight: bold; " +
                        "-fx-background-color: rgba(0,0,0,0.25); -fx-padding: 2 5; -fx-background-radius: 8;");
        HBox top = hboxRow(null, name, spacer(), typeChip);

        String descText = (card.description() == null || card.description().isBlank())
                ? "(sin descripción)" : card.description();
        Label description = styledLabel(descText, "-fx-text-fill: #ecf0f1; -fx-font-size: 12px;");
        description.setWrapText(true);

        HBox tagsRow = buildTagChipsRow(card);
        Label hint = styledLabel("Click para ver detalle", "-fx-text-fill: #8ea6c0; -fx-font-size: 10px;");

        VBox cardNode = new VBox(6, top, description, tagsRow, hint);
        cardNode.setFillWidth(true);
        cardNode.setMaxWidth(Double.MAX_VALUE);
        cardNode.setPrefWidth(Region.USE_COMPUTED_SIZE);
        cardNode.setMinHeight(Region.USE_PREF_SIZE);
        cardNode.setStyle(STYLE_CARD_NORMAL);
        cardNode.setOnMouseEntered(e -> cardNode.setStyle(STYLE_CARD_HOVER));
        cardNode.setOnMouseExited(e -> cardNode.setStyle(STYLE_CARD_NORMAL));
        cardNode.setOnMouseClicked(e -> handleAbrirDetalleCard(card, listId));
        prepareDnDCardSource(cardNode, card, listId);
        return cardNode;
    }

    private void handleAbrirDetalleCard(Card card, String sourceListId) {
        if (currentBoard == null || currentBoard.lists() == null) return;
        CardList sourceList = currentBoard.lists().stream()
                .filter(l -> Objects.equals(l.id(), sourceListId))
                .findFirst()
                .orElse(null);
        if (sourceList == null) return;
        viewRouter.showModalDetalleCard(
                boardService, boardId, card, sourceList,
                currentBoard.lists(), currentBoard.tags(),
                isBoardLocked(), this::cargarTablero);
    }

    private HBox buildTagChipsRow(Card card) {
        HBox row = new HBox(4);
        if (card.tagIds() == null) return row;
        for (String tagId : card.tagIds()) {
            Tag t = findTag(tagId);
            String label = t == null ? shortId(tagId) : t.name();
            String color = t == null ? "#7f8c8d" : safeColor(t.colorHex());
            Label chip = styledLabel(label,
                    "-fx-text-fill: white; -fx-font-size: 10px; " +
                            "-fx-background-color: " + color + "; " +
                            "-fx-padding: 2 6; -fx-background-radius: 10;");
            row.getChildren().add(chip);
        }
        return row;
    }

    // Filtrado por etiqueta

    private List<Card> getVisibleCardsForList(CardList list) {
        if (list == null) return List.of();
        if (selectedTagIdFilter == null) {
            return list.cards() == null ? List.of() : list.cards();
        }
        return filteredCardsByList.getOrDefault(list.id(), List.of());
    }

    private void cargarTarjetasFiltradasPorTag() {
        if (selectedTagIdFilter == null) {
            filteredCardsByList = Map.of();
            renderListas(currentBoard.lists());
            return;
        }
        boardService.getCardsByTag(boardId, selectedTagIdFilter)
                .thenAccept(taggedCards -> Platform.runLater(() -> {
                    TaggedCard[] safe = taggedCards == null ? new TaggedCard[0] : taggedCards;
                    filteredCardsByList = Arrays.stream(safe)
                            .filter(tc -> tc != null && tc.listId() != null && tc.card() != null)
                            .collect(Collectors.groupingBy(
                                    TaggedCard::listId,
                                    Collectors.mapping(TaggedCard::card, Collectors.toList())));
                    renderListas(currentBoard.lists());
                }))
                .exceptionally(ex -> {
                    Platform.runLater(() ->
                            showAlert(Alert.AlertType.ERROR, "Error filtrando por etiqueta", errorMsg(ex)));
                    return null;
                });
    }

    private void onFiltroTagChanged() {
        if (suppressTagFilterEvent || currentBoard == null) return;
        String selected = cmbFiltroTags.getValue();
        if (selected == null || selected.equals("Todas")) {
            selectedTagIdFilter = null;
            filteredCardsByList = Map.of();
            renderListas(currentBoard.lists());
        } else {
            Tag tag = findTagByName(selected);
            selectedTagIdFilter = tag == null ? null : tag.id();
            cargarTarjetasFiltradasPorTag();
        }
    }

    // Manejadores FXML
    @FXML
    void handleVolver(ActionEvent event) {
        viewRouter.showPrincipal();
    };

    @FXML
    void handleGestionMiembros(ActionEvent event) {
        if (currentBoard == null || currentBoard.members() == null) return;
        String myEmail = SessionManager.getUserEmail();
        
        List<Member> others = currentBoard.members().stream()
                .filter(m -> m.email() == null || !m.email().equals(myEmail))
                .toList();
                
        if (others.isEmpty()) {
            showAlert(Alert.AlertType.INFORMATION, "Gestión de miembros", "No hay otros miembros en el tablero.");
            return;
        }

        List<String> names = others.stream().map(m -> m.name() + " (" + m.role() + ")").toList();
        ChoiceDialog<String> dialog = new ChoiceDialog<>(names.getFirst(), names);
        dialog.setTitle("Gestión de miembros");
        dialog.setHeaderText("Selecciona el miembro que deseas gestionar");
        dialog.setContentText("Miembro:");
        dialog.showAndWait().ifPresent(selectedStr -> {
            Member member = others.get(names.indexOf(selectedStr));
            ChoiceDialog<String> actionDialog = new ChoiceDialog<>("Cambiar Rol", "Cambiar Rol", "Expulsar");
            actionDialog.setTitle("Acción para " + member.name());
            actionDialog.setHeaderText("¿Qué deseas hacer con " + member.name() + "?");
            actionDialog.setContentText("Acción:");
            actionDialog.showAndWait().ifPresent(action -> {
                if ("Expulsar".equals(action)) {
                    if (confirm("Confirmar expulsión", "¿Seguro que quieres expulsar a " + member.name() + "?")) {
                        boardService.removeMember(boardId, member.userId())
                            .thenAccept(this::onBoardUpdated)
                            .exceptionally(ex -> {
                                Platform.runLater(() -> showAlert(Alert.AlertType.ERROR, "Error", "No se pudo expulsar al miembro."));
                                return null;
                            });
                    }
                } else if ("Cambiar Rol".equals(action)) {
                    List<String> roles = List.of("READER", "WRITER");
                    ChoiceDialog<String> roleDialog = new ChoiceDialog<>(member.role(), roles);
                    roleDialog.setTitle("Cambiar Rol");
                    roleDialog.setHeaderText("Selecciona el nuevo rol para " + member.name());
                    roleDialog.setContentText("Rol:");
                    roleDialog.showAndWait().ifPresent(newRole -> {
                        if (!newRole.equals(member.role())) {
                            boardService.changeMemberRole(boardId, member.userId(), newRole)
                                .thenAccept(this::onBoardUpdated)
                                .exceptionally(ex -> {
                                    Platform.runLater(() -> showAlert(Alert.AlertType.ERROR, "Error", "No se pudo cambiar el rol."));
                                    return null;
                                });
                        }
                    });
                }
            });
        });
    }

    @FXML
    void handleRefrescar(ActionEvent event) {
        invalidateHistoryCache();
        cargarTablero();
    }

    @FXML
    void handleLimpiarFiltro(ActionEvent event) {
        selectedTagIdFilter = null;
        filteredCardsByList = Map.of();
        cmbFiltroTags.setValue("Todas");
        if (currentBoard != null) renderListas(currentBoard.lists());
    }

    @FXML
    void handleLockUnlockTablero(ActionEvent event) {
        if (currentBoard == null) return;
        CompletableFuture<Board> action = isBoardLocked()
                ? boardService.unlockBoard(boardId)
                : boardService.lockBoard(boardId);
        String errorMsg = isBoardLocked() ? "Error desbloqueando tablero" : "Error bloqueando tablero";
        action.thenAccept(this::onBoardUpdated)
                .exceptionally(ex -> {
                    Platform.runLater(() -> showAlert(Alert.AlertType.ERROR, errorMsg, errorMsg(ex)));
                    return null;
                });
    }

    @FXML
    void handleRenombrarTablero(ActionEvent event) {
        if (currentBoard == null) return;
        askText("Renombrar tablero", "Nuevo nombre:", currentBoard.name())
                .filter(s -> !s.isBlank())
                .ifPresent(name ->
                        boardService.renameBoard(boardId, name.trim())
                                .thenAccept(this::onBoardUpdated)
                                .exceptionally(ex -> {
                                    Platform.runLater(() ->
                                            showAlert(Alert.AlertType.ERROR, "Error renombrando tablero", errorMsg(ex)));
                                    System.out.println(errorMsg(ex));
                                    return null;
                                }));
    }

    @FXML
    void handleEliminarTablero(ActionEvent event) {
        if (!confirm("Eliminar tablero", "¿Seguro que quieres eliminar este tablero?")) return;
        boardService.deleteBoard(boardId)
                .thenAccept(v -> Platform.runLater(viewRouter::showPrincipal))
                .exceptionally(ex -> {
                    Platform.runLater(() ->
                            showAlert(Alert.AlertType.ERROR, "Error eliminando tablero", errorMsg(ex)));
                    return null;
                });
    }

    @FXML
    void handleNuevaLista(ActionEvent event) {
        viewRouter.showModalLista("Nueva lista", "", 50L).ifPresent(data ->
                boardService.addList(boardId, data.name().trim(), data.maxSize())
                        .thenAccept(this::onBoardUpdated)
                        .exceptionally(ex -> {
                            Platform.runLater(() ->
                                    showAlert(Alert.AlertType.ERROR, "Error creando lista", errorMsg(ex)));
                            return null;
                        }));
    }

    @FXML
    void handleVerHistorialCompleto(ActionEvent event) {
        viewRouter.showModalHistorial("Historial completo", boardService, boardId);
    }

    @FXML
    void handleNuevaEtiqueta(ActionEvent event) {
        viewRouter.showModalTag("Nueva etiqueta", "", "#3A86FF", "Crear")
                .ifPresent(data -> {
                    String normalizedName = data.name().trim();
                    if (tagNameExists(normalizedName, null)) {
                        showAlert(Alert.AlertType.WARNING, "Etiqueta duplicada",
                                "Ya existe una etiqueta con ese nombre. Elige otro distinto.");
                        return;
                    }
                    boardService.addTag(boardId, normalizedName, data.colorHex())
                            .thenAccept(this::onBoardUpdated)
                            .exceptionally(ex -> {
                                Platform.runLater(() ->
                                        showAlert(Alert.AlertType.WARNING, "No se pudo crear la etiqueta", friendlyTagError(ex)));
                                return null;
                            });
                });
    }

    @FXML
    void handleInvitarMiembro(ActionEvent event) {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Invitar a tablero");
        dialog.setHeaderText("Introduce el correo electrónico del usuario que quieres invitar");
        dialog.setContentText("Correo electrónico:");

        Optional<String> result = dialog.showAndWait();
        result.ifPresent(email -> {
            if (!email.isBlank()) {
                boardService.inviteByEmail(boardId, email)
                    .thenAccept(v -> {
                        Platform.runLater(() -> {
                            showAlert(Alert.AlertType.INFORMATION, "Éxito", "Invitación enviada correctamente a " + email);
                        });
                    })
                    .exceptionally(ex -> {
                        Platform.runLater(() -> showAlert(Alert.AlertType.ERROR, "Error", "No se pudo enviar la invitación. Verifica el correo."));
                        return null;
                    });
            }
        });
    }

    // Acciones sobre listas

    private void showListActionsMenu(Button anchor, CardList list) {
        boolean locked = isBoardLocked();

        CustomMenuItem info = createListMenuItem("Ver información", () -> showListInfo(list));
        CustomMenuItem rename = createListMenuItem("Renombrar", () -> handleRenombrarLista(list));
        CustomMenuItem newTask = createListMenuItem("Nueva card TASK", () -> handleNuevaTaskCard(list));
        CustomMenuItem newCheck = createListMenuItem("Nueva card CHECKLIST", () -> handleNuevaChecklistCard(list));
        CustomMenuItem delete = createListMenuItem("Eliminar lista", () -> handleEliminarLista(list));

        rename.setDisable(locked);
        newTask.setDisable(locked);
        newCheck.setDisable(locked);
        delete.setDisable(locked || list.undroppable());

        ContextMenu menu = new ContextMenu(info, new SeparatorMenuItem(),
                rename, newTask, newCheck, new SeparatorMenuItem(), delete);
        menu.setStyle(STYLE_CONTEXT_MENU);
        menu.show(anchor, Side.BOTTOM, 0, 4);
    }

    private void showListInfo(CardList list) {
        showAlert(Alert.AlertType.INFORMATION, "Info lista",
                "ID: " + list.id() + "\n" +
                        "Título: " + list.title() + "\n" +
                        "Tarjetas: " + (list.cards() == null ? 0 : list.cards().size()) + "\n" +
                        "MaxSize: " + list.maxSize() + "\n" +
                        "Undroppable: " + list.undroppable());
    }

    private void handleRenombrarLista(CardList list) {
        askText("Renombrar lista", "Nuevo nombre:", list.title())
                .filter(s -> !s.isBlank())
                .ifPresent(name ->
                        boardService.renameList(boardId, list.id(), name.trim())
                                .thenAccept(this::onBoardUpdated)
                                .exceptionally(ex -> {
                                    Platform.runLater(() ->
                                            showAlert(Alert.AlertType.ERROR, "Error renombrando lista", errorMsg(ex)));
                                    return null;
                                }));
    }

    private void handleEliminarLista(CardList list) {
        if (list.undroppable()) {
            showAlert(Alert.AlertType.WARNING, "Operación no permitida",
                    "No puedes eliminar la lista de completadas.");
            return;
        }
        if (!confirm("Eliminar lista", "¿Eliminar lista '" + list.title() + "'?")) return;
        boardService.removeList(boardId, list.id())
                .thenAccept(this::onBoardUpdated)
                .exceptionally(ex -> {
                    Platform.runLater(() ->
                            showAlert(Alert.AlertType.ERROR, "Error eliminando lista", errorMsg(ex)));
                    return null;
                });
    }

    private void moveListByDelta(CardList list, int delta) {
        if (currentBoard == null || currentBoard.lists() == null) return;
        if (isBoardLocked()) {
            showAlert(Alert.AlertType.INFORMATION, "Tablero bloqueado",
                    "No se pueden mover listas mientras el tablero esté bloqueado.");
            return;
        }
        List<CardList> lists = currentBoard.lists();
        int oldIndex = indexOfList(list, lists);
        if (oldIndex < 0) return;

        int targetIndex = oldIndex + delta;
        if (targetIndex < 0 || targetIndex >= lists.size()) return;

        boardService.moveList(boardId, list.id(), targetIndex)
                .thenAccept(this::onBoardUpdated)
                .exceptionally(ex -> {
                    Platform.runLater(() ->
                            showAlert(Alert.AlertType.ERROR, "Error reordenando lista", errorMsg(ex)));
                    return null;
                });
    }

    // Acciones sobre tarjetas

    private void handleNuevaTaskCard(CardList list) {
        handleNuevaCard(list, "TASK");
    }

    private void handleNuevaChecklistCard(CardList list) {
        handleNuevaCard(list, "CHECKLIST");
    }

    private void handleNuevaCard(CardList list, String preferredType) {
        if (currentBoard == null) return;
        if (isBoardLocked()) {
            showAlert(Alert.AlertType.INFORMATION, "Tablero bloqueado",
                    "No se pueden añadir tarjetas mientras el tablero esté bloqueado.");
            return;
        }
        ControladorModalCardFX.CardModalConfig config = new ControladorModalCardFX.CardModalConfig(
                "Nueva tarjeta", preferredType, false, "", "",
                List.of(), currentBoard.tags(), List.of(), true, true);

        viewRouter.showModalCard(config).ifPresent(data -> {
            CompletableFuture<Board> future = "TASK".equalsIgnoreCase(data.type())
                    ? boardService.createTaskCard(boardId, list.id(), data.name(), data.description(),
                    toSubTaskRequests(data.items()), data.selectedTagIds())
                    : boardService.createChecklistCard(boardId, list.id(), data.name(), data.description(),
                    data.items(), data.selectedTagIds());

            String errorTitle = "TASK".equalsIgnoreCase(data.type())
                    ? "Error creando CardTask" : "Error creando CardChecklist";

            future.thenAccept(this::onBoardUpdated)
                    .exceptionally(ex -> {
                        Platform.runLater(() ->
                                showAlert(Alert.AlertType.WARNING, errorTitle,
                                        friendlyCardCapacityError(ex, "No se pudo crear la tarjeta.")));
                        return null;
                    });
        });
    }



    // Gestión de items (subtareas / checklist)



    private void handleModificarEtiqueta(Tag tag) {
        viewRouter.showModalTag("Modificar etiqueta", tag.name(), safeColor(tag.colorHex()), "Guardar")
                .ifPresent(data -> {
                    String newName = data.name().trim();
                    String newColor = normalizeColor(data.colorHex());

                    if (tagNameExists(newName, tag.id())) {
                        showAlert(Alert.AlertType.WARNING, "Etiqueta duplicada",
                                "Ya existe una etiqueta con ese nombre. Elige otro distinto.");
                        return;
                    }

                    boolean nameChanged = !Objects.equals(tag.name(), newName);
                    boolean colorChanged = !Objects.equals(
                            safeColor(tag.colorHex()).toUpperCase(Locale.ROOT),
                            newColor.toUpperCase(Locale.ROOT));

                    if (!nameChanged && !colorChanged) return;

                    CompletableFuture<Board> chain = CompletableFuture.completedFuture(currentBoard);
                    if (nameChanged)
                        chain = chain.thenCompose(b -> boardService.renameTag(boardId, tag.id(), newName));
                    if (colorChanged)
                        chain = chain.thenCompose(b -> boardService.recolorTag(boardId, tag.id(), newColor));

                    chain.thenAccept(this::onBoardUpdated)
                            .exceptionally(ex -> {
                                Platform.runLater(() ->
                                        showAlert(Alert.AlertType.WARNING, "No se pudo modificar la etiqueta", friendlyTagError(ex)));
                                return null;
                            });
                });
    }

    private void handleEliminarEtiqueta(Tag tag) {
        if (!confirm("Eliminar etiqueta", "¿Eliminar etiqueta '" + tag.name() + "'?")) return;
        boardService.removeTag(boardId, tag.id())
                .thenAccept(this::onBoardUpdated)
                .exceptionally(ex -> {
                    Platform.runLater(() ->
                            showAlert(Alert.AlertType.ERROR, "Error eliminando etiqueta", errorMsg(ex)));
                    return null;
                });
    }

    // Diálogos

    private Optional<String> askText(String title, String header, String defaultValue) {
        return viewRouter.showModalTexto(title, header, defaultValue);
    }


    private boolean confirm(String title, String message) {
        return viewRouter.showModalConfirmacion(title, message);
    }

    // Historial

    private void renderHistorial() {
        if (contenedorHistorial == null) return;
        loadHistory(false, this::renderHistorialPreview);
    }

    private void loadHistory(boolean forceRefresh, java.util.function.Consumer<List<HistoryEntry>> onSuccess) {
        if (!forceRefresh && historyLoaded) {
            Platform.runLater(() -> onSuccess.accept(historyCache));
            return;
        }
        boardService.getBoardHistoryPage(boardId, 0, HISTORY_PREVIEW_LIMIT, "occurredAt", "desc")
                .thenAccept(page -> Platform.runLater(() -> {
                    historyCache = (page == null || page.items() == null) ? List.of() : page.items();
                    historyLoaded = true;
                    onSuccess.accept(historyCache);
                }))
                .exceptionally(ex -> {
                    Platform.runLater(() -> {
                        historyLoaded = false;
                        historyCache = List.of();
                        contenedorHistorial.getChildren().clear();
                        contenedorHistorial.getChildren().add(
                                styledLabel("Error cargando historial", "-fx-text-fill: #e67e22; -fx-font-size: 12px;"));
                    });
                    return null;
                });
    }

    private void renderHistorialPreview(List<HistoryEntry> history) {
        contenedorHistorial.getChildren().clear();
        if (history == null || history.isEmpty()) {
            contenedorHistorial.getChildren().add(
                    styledLabel("Sin historial todavía", "-fx-text-fill: #95a5a6; -fx-font-size: 12px;"));
            return;
        }
        history.stream()
                .limit(HISTORY_PREVIEW_LIMIT)
                .map(this::buildHistoryPreviewRow)
                .forEach(contenedorHistorial.getChildren()::add);
    }

    private VBox buildHistoryPreviewRow(HistoryEntry h) {
        Label type = styledLabel(
                h.eventType() == null ? "EVENT" : h.eventType(),
                "-fx-text-fill: #8fd3ff; -fx-font-size: 10px; -fx-font-weight: bold;");

        String actorText = resolveHistoryActor(h);
        Label by = styledLabel("by " + actorText,
                "-fx-text-fill: #f1c40f; -fx-font-size: 10px; -fx-font-weight: bold; " +
                        "-fx-background-color: rgba(0,0,0,0.25); -fx-padding: 2 6; -fx-background-radius: 10;");
        String tooltipText = buildHistoryActorTooltip(h);
        if (!tooltipText.isBlank()) by.setTooltip(new Tooltip(tooltipText));

        HBox top = new HBox(6, type, by);
        top.setAlignment(Pos.CENTER_LEFT);

        Label desc = styledLabel(
                h.description() == null ? "(sin descripción)" : h.description(),
                "-fx-text-fill: #ecf0f1; -fx-font-size: 12px;");
        desc.setWrapText(true);

        Label date = styledLabel(formatHistoryDate(h.occurredAt()),
                "-fx-text-fill: #95a5a6; -fx-font-size: 10px;");

        VBox row = new VBox(4, top, desc, date);
        row.setStyle("-fx-background-color: rgba(255,255,255,0.06); -fx-background-radius: 8; -fx-padding: 7 8;");
        return row;
    }

    private String resolveHistoryActor(HistoryEntry h) {
        if (h == null) return "system";
        if (h.executedByEmail() != null && !h.executedByEmail().isBlank()) return h.executedByEmail();
        if (h.executedByName() != null && !h.executedByName().isBlank()) return h.executedByName();
        if (h.executedById() != null && !h.executedById().isBlank()) return shortId(h.executedById());
        return "system";
    }

    private String buildHistoryActorTooltip(HistoryEntry h) {
        if (h == null) return "";
        StringBuilder sb = new StringBuilder();
        if (h.executedByName() != null && !h.executedByName().isBlank())
            sb.append("Name: ").append(h.executedByName()).append("\n");
        if (h.executedByEmail() != null && !h.executedByEmail().isBlank())
            sb.append("Email: ").append(h.executedByEmail()).append("\n");
        if (h.executedById() != null && !h.executedById().isBlank())
            sb.append("Id: ").append(h.executedById());
        return sb.toString().trim();
    }

    private String formatHistoryDate(String raw) {
        if (raw == null || raw.isBlank()) return "-";
        try {
            return java.time.LocalDateTime.parse(raw)
                    .format(java.time.format.DateTimeFormatter.ofPattern("dd/MM HH:mm"));
        } catch (Exception ignored) {
            return raw;
        }
    }

    private void invalidateHistoryCache() {
        historyCache = List.of();
        historyLoaded = false;
    }

    // Utilidades de estado del tablero

    private boolean isBoardLocked() {
        return currentBoard != null && "LOCKED".equalsIgnoreCase(currentBoard.state());
    }

    private boolean isFirstList(CardList list) {
        if (currentBoard == null || currentBoard.lists() == null || currentBoard.lists().isEmpty())
            return true;
        return Objects.equals(currentBoard.lists().getFirst().id(), list.id());
    }

    private boolean isLastList(CardList list) {
        if (currentBoard == null || currentBoard.lists() == null || currentBoard.lists().isEmpty())
            return true;
        return Objects.equals(currentBoard.lists().getLast().id(), list.id());
    }

    private int indexOfList(CardList list, List<CardList> lists) {
        for (int i = 0; i < lists.size(); i++)
            if (Objects.equals(lists.get(i).id(), list.id())) return i;
        return -1;
    }

    // Utilidades de búsqueda

    private Tag findTag(String tagId) {
        if (currentBoard == null || currentBoard.tags() == null) return null;
        return currentBoard.tags().stream()
                .filter(t -> Objects.equals(t.id(), tagId))
                .findFirst().orElse(null);
    }

    private Tag findTagByName(String name) {
        if (currentBoard == null || currentBoard.tags() == null) return null;
        return currentBoard.tags().stream()
                .filter(t -> Objects.equals(t.name(), name))
                .findFirst().orElse(null);
    }

    // Construcción de UI

    private Button miniButton(String text) {
        Button b = new Button(text);
        b.setStyle(STYLE_MINI_BUTTON);
        return b;
    }

    private Button miniDangerButton(String text) {
        Button b = new Button(text);
        b.setStyle(STYLE_MINI_BUTTON_DANGER);
        return b;
    }

    private Label styledLabel(String text, String style) {
        Label l = new Label(text);
        l.setStyle(style);
        return l;
    }

    private Label emptyLabel(String text) {
        return styledLabel(text, "-fx-text-fill: #95a5a6;");
    }

    private Region spacer() {
        Region r = new Region();
        HBox.setHgrow(r, Priority.ALWAYS);
        return r;
    }

    private HBox hboxRow(String style, Node... nodes) {
        HBox row = new HBox(6, nodes);
        row.setAlignment(Pos.CENTER_LEFT);
        if (style != null) row.setStyle(style);
        return row;
    }

    private CustomMenuItem createListMenuItem(String text, Runnable action) {
        Label label = new Label(text);
        label.setStyle("-fx-text-fill: #eaf3ff; -fx-font-size: 12.5px; -fx-font-weight: 700;");

        HBox box = new HBox(label);
        box.setAlignment(Pos.CENTER_LEFT);

        String baseStyle =
                "-fx-background-color: rgba(255,255,255,0.06); " +
                        "-fx-background-radius: 9; -fx-padding: 7 11 7 11;";
        String hoverStyle =
                "-fx-background-color: linear-gradient(to right, rgba(106,17,203,0.65), rgba(37,117,252,0.65)); " +
                        "-fx-background-radius: 9; -fx-padding: 7 11 7 11; -fx-cursor: hand;";
        String pressedStyle =
                "-fx-background-color: linear-gradient(to right, rgba(106,17,203,0.85), rgba(37,117,252,0.85)); " +
                        "-fx-background-radius: 9; -fx-padding: 7 11 7 11; -fx-cursor: hand;";

        box.setStyle(baseStyle);
        box.setOnMouseEntered(e -> box.setStyle(hoverStyle));
        box.setOnMouseExited(e -> box.setStyle(baseStyle));
        box.setOnMousePressed(e -> box.setStyle(pressedStyle));
        box.setOnMouseReleased(e -> box.setStyle(box.isHover() ? hoverStyle : baseStyle));

        CustomMenuItem item = new CustomMenuItem(box, true);
        item.setStyle("-fx-background-color: transparent; -fx-background-insets: 0; -fx-padding: 0;");
        item.setOnAction(e -> action.run());
        return item;
    }

    // Estilos de scroll

    // Aplica el tema visual estándar a cualquier ScrollPane con barra vertical
    private void styleVerticalScrollPane(ScrollPane sp) {
        Platform.runLater(() -> Platform.runLater(() -> {
            if (sp == null || sp.getScene() == null) return;
            sp.applyCss();
            sp.layout();
            sp.setStyle("-fx-background: transparent; -fx-background-color: transparent;");
            sp.lookupAll(".viewport")
                    .forEach(n -> n.setStyle("-fx-background-color: transparent;"));
            sp.lookupAll(".scroll-bar:vertical")
                    .forEach(n -> n.setStyle("-fx-background-color: rgba(255,255,255,0.10); " +
                            "-fx-background-radius: 8; -fx-pref-width: 12;"));
            sp.lookupAll(".scroll-bar:vertical .thumb")
                    .forEach(n -> n.setStyle("-fx-background-color: linear-gradient(to bottom, #6a11cb, #2575fc); " +
                            "-fx-background-radius: 8;"));
            sp.lookupAll(".scroll-bar:vertical .track")
                    .forEach(n -> n.setStyle("-fx-background-color: rgba(255,255,255,0.10); " +
                            "-fx-background-radius: 8;"));
            sp.lookupAll(".increment-button, .decrement-button")
                    .forEach(n -> n.setStyle("-fx-background-color: transparent; -fx-padding: 0;"));
        }));
    }

    // El scroll horizontal del tablero tiene propiedades extra de focus y radio distintos
    private void applyBoardScrollStyles() {
        Platform.runLater(() -> Platform.runLater(() -> {
            if (scrollListas == null || scrollListas.getScene() == null) return;
            scrollListas.applyCss();
            scrollListas.layout();
            scrollListas.setStyle(
                    "-fx-background: transparent; -fx-background-color: transparent; " +
                            "-fx-padding: 0; -fx-focus-color: transparent; -fx-faint-focus-color: transparent;");
            scrollListas.lookupAll(".viewport")
                    .forEach(n -> n.setStyle("-fx-background-color: transparent;"));
            scrollListas.lookupAll(".scroll-bar:horizontal")
                    .forEach(n -> n.setStyle("-fx-background-color: rgba(255,255,255,0.12); " +
                            "-fx-background-radius: 10; -fx-pref-height: 12;"));
            scrollListas.lookupAll(".scroll-bar:horizontal .thumb")
                    .forEach(n -> n.setStyle("-fx-background-color: linear-gradient(to right, #6a11cb, #2575fc); " +
                            "-fx-background-radius: 10;"));
            scrollListas.lookupAll(".scroll-bar:horizontal .track")
                    .forEach(n -> n.setStyle("-fx-background-color: rgba(255,255,255,0.10); " +
                            "-fx-background-radius: 10;"));
            scrollListas.lookupAll(".increment-button, .decrement-button")
                    .forEach(n -> n.setStyle("-fx-background-color: transparent; -fx-padding: 0;"));
        }));
    }

    private void applyInputTheme() {
        if (splitMain == null) return;
        Platform.runLater(() -> Platform.runLater(() -> {
            if (splitMain.getScene() == null) return;
            String inputStyle = "-fx-background-color: rgba(255,255,255,0.08); " +
                    "-fx-text-fill: #ecf0f1; -fx-prompt-text-fill: #95a5a6; " +
                    "-fx-background-radius: 12; -fx-border-color: #3a4a5c; -fx-border-radius: 12; -fx-padding: 9;";
            splitMain.lookupAll(".text-field, .password-field, .text-area")
                    .forEach(n -> n.setStyle(inputStyle));
            splitMain.lookupAll(".text-area .content")
                    .forEach(n -> n.setStyle("-fx-background-color: rgba(255,255,255,0.06); -fx-background-radius: 10;"));
        }));
    }

    private void applySplitPaneStyles() {
        Platform.runLater(() -> Platform.runLater(() -> {
            if (splitMain == null || splitMain.getScene() == null) return;
            splitMain.lookupAll(".split-pane-divider")
                    .forEach(n -> n.setStyle("-fx-background-color: rgba(255,255,255,0.12); -fx-padding: 1;"));
            splitMain.lookupAll(".split-pane-divider:hover")
                    .forEach(n -> n.setStyle("-fx-background-color: rgba(106,17,203,0.45); -fx-padding: 1;"));
        }));
    }

    // Utilidades generales

    private String safeColor(String colorHex) {
        if (colorHex == null || colorHex.isBlank()) return "#7f8c8d";
        return colorHex.startsWith("#") ? colorHex : "#" + colorHex;
    }

    private String normalizeColor(String colorHex) {
        String c = colorHex == null ? "" : colorHex.trim();
        if (c.isEmpty()) return "#7f8c8d";
        return c.startsWith("#") ? c : "#" + c;
    }

    private String bestContrastingTextColor(String hexColor) {
        try {
            String clean = hexColor == null ? "" : hexColor.replace("#", "");
            if (clean.length() != 6) return "#ffffff";
            int r = Integer.parseInt(clean.substring(0, 2), 16);
            int g = Integer.parseInt(clean.substring(2, 4), 16);
            int b = Integer.parseInt(clean.substring(4, 6), 16);
            double luminance = (0.2126 * r + 0.7152 * g + 0.0722 * b) / 255.0;
            return luminance > 0.60 ? "#1f2d3d" : "#ffffff";
        } catch (Exception ignored) {
            return "#ffffff";
        }
    }

    private String shortId(String id) {
        if (id == null) return "-";
        return id.length() <= 8 ? id : id.substring(0, 8) + "...";
    }

    private String errorMsg(Throwable ex) {
        String msg = ex == null ? null : ex.getMessage();
        return (msg == null || msg.isBlank()) ? "Error desconocido" : msg;
    }

    private String friendlyTagError(Throwable ex) {
        String normalized = errorMsg(ex).toLowerCase(Locale.ROOT);
        if (normalized.contains("409") || normalized.contains("conflict") ||
                normalized.contains("already") || normalized.contains("exist"))
            return "Ya existe una etiqueta con ese nombre.";
        if (normalized.contains("400") || normalized.contains("bad request") ||
                normalized.contains("color") || normalized.contains("hex"))
            return "Datos de etiqueta inválidos. Revisa nombre y color.";
        return "No se pudo completar la operación de etiquetas. Inténtalo de nuevo.";
    }

    private String friendlyCardCapacityError(Throwable ex, String fallback) {
        String normalized = errorMsg(ex).toLowerCase(Locale.ROOT);
        if (normalized.contains("ha alcanzado su límite máximo")
                || normalized.contains("lista llena")
                || normalized.contains("list full")
                || normalized.contains("max="))
            return "La lista destino está llena. Mueve o elimina alguna tarjeta y vuelve a intentarlo.";
        return fallback;
    }

    private boolean tagNameExists(String name, String excludeTagId) {
        if (name == null || name.isBlank() || currentBoard == null || currentBoard.tags() == null)
            return false;
        String normalized = name.trim().toLowerCase(Locale.ROOT);
        return currentBoard.tags().stream()
                .filter(t -> excludeTagId == null || !Objects.equals(excludeTagId, t.id()))
                .map(t -> t.name() == null ? "" : t.name().trim().toLowerCase(Locale.ROOT))
                .anyMatch(normalized::equals);
    }

    private List<CreateSubTaskRequest> toSubTaskRequests(List<String> items) {
        return items.stream()
                .map(item -> item == null ? "" : item.trim())
                .filter(line -> !line.isBlank())
                .map(line -> {
                    String name = line;
                    String description = "";
                    if (line.contains("::")) {
                        String[] parts = line.split("::", 2);
                        name = parts[0].trim();
                        description = parts.length > 1 ? parts[1].trim() : "";
                    }
                    return new CreateSubTaskRequest(name, description);
                })
                .filter(req -> req.name() != null && !req.name().isBlank())
                .toList();
    }

    //Drag & Drop

    //Drag dn drop source, es decir, la tarjeta que queremos coger
    private void prepareDnDCardSource(Node cardNode, Card card, String sourceListId) {
        cardNode.setUserData(new DragCardPayload(card.id(), sourceListId));
        cardNode.setOnDragDetected(event -> {
            if (isBoardLocked()) return;
            Dragboard db = cardNode.startDragAndDrop(TransferMode.MOVE);

            //La imagen al arrastrar es la propia card
            javafx.scene.SnapshotParameters params = new javafx.scene.SnapshotParameters();
            params.setFill(javafx.scene.paint.Color.TRANSPARENT);
            db.setDragView(cardNode.snapshot(params, null));
            
            ClipboardContent content = new ClipboardContent();
            content.putString(card.id() + "|" + sourceListId);
            db.setContent(content);
            event.consume();
        });
    }

    //Drag and drop tarjet, es decir, la lista donde se pueden dropear objetos agarrados
    private void prepareDnDDropTarget(Node listCardsBox, String targetListId) {
        listCardsBox.setUserData(targetListId);

        //Mientras la card esté encima se comprueba si se le puede permitir soltarse encima de este nodo
        listCardsBox.setOnDragOver(event -> {
            if (event.getGestureSource() != listCardsBox && event.getDragboard().hasString()) {
                String[] data = event.getDragboard().getString().split("\\|");
                if (data.length == 2 && !data[1].equals(targetListId) && !isBoardLocked()) {
                    event.acceptTransferModes(TransferMode.MOVE);
                }
            }
            event.consume();
        });

        //Al entrar en hover añadimos un estilo que indique que se puede dropear aquí
        listCardsBox.setOnDragEntered(event -> {
            if (event.getGestureSource() != listCardsBox && event.getDragboard().hasString()) {
                String[] data = event.getDragboard().getString().split("\\|");
                if (data.length == 2 && !data[1].equals(targetListId) && !isBoardLocked()) {
                    listCardsBox.setStyle(STYLE_LIST_COLUMN + "-fx-background-color: rgba(255, 255, 255, 0.15);");
                }
            }
            event.consume();
        });

        //Al salir del hover eliminamos el estilo indicador
        listCardsBox.setOnDragExited(event -> {
            listCardsBox.setStyle(STYLE_LIST_COLUMN);
            event.consume();
        });

        //Al dropear la card, comprobamos que sea válido el evento, lo notificamos a la api y actualizamos el tablero
        listCardsBox.setOnDragDropped(event -> {
            Dragboard db = event.getDragboard();
            boolean success = false;
            if (db.hasString()) {
                String[] data = db.getString().split("\\|");
                if (data.length == 2) {
                    String cardId = data[0];
                    String sourceListId = data[1];

                    if (!sourceListId.equals(targetListId)) {
                        boardService.moveCard(boardId, cardId, sourceListId, targetListId)
                                .thenAccept(this::onBoardUpdated)
                                .exceptionally(ex -> {
                                    Platform.runLater(() ->
                                            showAlert(Alert.AlertType.ERROR, "Error moviendo tarjeta", errorMsg(ex)));
                                    return null;
                                });
                        success = true;
                    }
                }
            }
            event.setDropCompleted(success);
            event.consume();
        });
    }

    private record DragCardPayload(String cardId, String sourceListId) {}
}
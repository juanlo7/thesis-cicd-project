package es.umu.fium.pds.flowboard.client.model.service;

import es.umu.fium.pds.flowboard.client.core.Api.ApiClient;
import es.umu.fium.pds.flowboard.client.model.Entities.Board;
import es.umu.fium.pds.flowboard.client.model.Entities.HistoryEntry;
import es.umu.fium.pds.flowboard.client.model.Entities.HistoryPageResponse;
import es.umu.fium.pds.flowboard.client.model.Entities.Tag;
import es.umu.fium.pds.flowboard.client.model.Entities.TaggedCard;
import es.umu.fium.pds.flowboard.client.model.dto.*;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

public class BoardService {
    private final ApiClient apiClient;

    public BoardService(ApiClient apiClient) {
        this.apiClient = apiClient;
    }

    public CompletableFuture<String> createBoard(
            String name,
            String defaultListTitle,
            String finishedListTitle,
            Long defaultListMaxSize,
            Long finishedListMaxSize
    ) {
        CreateBoardRequest request = new CreateBoardRequest(
                name,
                finishedListTitle,
                defaultListTitle,
                finishedListMaxSize,
                defaultListMaxSize
        );
        return apiClient.post("/app/v1/boards", request, Board.class).thenApply(response -> "");
    }

    public CompletableFuture<Board[]> getMyBoards() {
        return apiClient.get("/app/v1/boards", Board[].class);
    }

    public CompletableFuture<Board> getBoardById(String id) {
        return apiClient.get("/app/v1/boards/" + id, Board.class);
    }

    public CompletableFuture<Board> renameBoard(String boardId, String newName) {
        return apiClient.put("/app/v1/boards/" + boardId, new RenameBoardRequest(newName), Board.class);
    }

    public CompletableFuture<Void> deleteBoard(String boardId) {
        return apiClient.delete("/app/v1/boards/" + boardId, String.class).thenApply(r -> null);
    }

    public CompletableFuture<Board> lockBoard(String boardId) {
        return apiClient.post("/app/v1/boards/" + boardId + "/lock", null, Board.class);
    }

    public CompletableFuture<Board> unlockBoard(String boardId) {
        return apiClient.post("/app/v1/boards/" + boardId + "/unlock", null, Board.class);
    }

    public CompletableFuture<Board> addList(String boardId, String name, Long maxSize) {
        return apiClient.post("/app/v1/boards/" + boardId + "/lists", new AddListRequest(name, maxSize), Board.class);
    }

    public CompletableFuture<Board> renameList(String boardId, String listId, String newName) {
        return apiClient.put("/app/v1/boards/" + boardId + "/lists/" + listId, new RenameListRequest(newName), Board.class);
    }

    public CompletableFuture<Board> removeList(String boardId, String listId) {
        return apiClient.delete("/app/v1/boards/" + boardId + "/lists/" + listId, Board.class);
    }

    public CompletableFuture<Board> moveList(String boardId, String listId, int targetIndex) {
        return apiClient.post("/app/v1/boards/" + boardId + "/lists/" + listId + "/move", Map.of("targetIndex", targetIndex), Board.class);
    }

    public CompletableFuture<Board> createTaskCard(String boardId, String listId, String name, String description, List<CreateSubTaskRequest> subTasks, List<String> tagIds) {
        CreateTaskCardRequest request = new CreateTaskCardRequest(name, description, subTasks, tagIds);
        return apiClient.post("/app/v1/boards/" + boardId + "/lists/" + listId + "/cards/task", request, Board.class);
    }

    public CompletableFuture<Board> createChecklistCard(String boardId, String listId, String name, String description, List<String> checkItems, List<String> tagIds) {
        CreateChecklistCardRequest request = new CreateChecklistCardRequest(name, description, checkItems, tagIds);
        return apiClient.post("/app/v1/boards/" + boardId + "/lists/" + listId + "/cards/checklist", request, Board.class);
    }

    public CompletableFuture<Board> updateCard(String boardId, String cardId, String name, String description) {
        UpdateCardRequest request = new UpdateCardRequest(name, description);
        return apiClient.put("/app/v1/boards/" + boardId + "/cards/" + cardId, request, Board.class);
    }

    public CompletableFuture<Board> deleteCard(String boardId, String listId, String cardId) {
        return apiClient.delete("/app/v1/boards/" + boardId + "/lists/" + listId + "/cards/" + cardId, Board.class);
    }

    public CompletableFuture<Board> moveCard(String boardId, String cardId, String sourceListId, String targetListId) {
        MoveCardRequest request = new MoveCardRequest(sourceListId, targetListId);
        return apiClient.post("/app/v1/boards/" + boardId + "/cards/" + cardId + "/move", request, Board.class);
    }

    public CompletableFuture<Board> completeCard(String boardId, String cardId, String sourceListId) {
        CompleteCardRequest request = new CompleteCardRequest(sourceListId);
        return apiClient.post("/app/v1/boards/" + boardId + "/cards/" + cardId + "/complete", request, Board.class);
    }

    public CompletableFuture<Board> addSubTask(String boardId, String cardId, String name, String description) {
        return apiClient.post("/app/v1/boards/" + boardId + "/cards/" + cardId + "/subtasks", Map.of(
                "name", name,
                "description", description == null ? "" : description
        ), Board.class);
    }

    public CompletableFuture<Board> removeSubTask(String boardId, String cardId, String subTaskId) {
        return apiClient.delete("/app/v1/boards/" + boardId + "/cards/" + cardId + "/subtasks/" + subTaskId, Board.class);
    }

    public CompletableFuture<Board> updateSubTask(String boardId, String cardId, String subTaskId, String name, String description) {
        return apiClient.put(
                "/app/v1/boards/" + boardId + "/cards/" + cardId + "/subtasks/" + subTaskId,
                Map.of(
                        "name", name,
                        "description", description == null ? "" : description
                ),
                Board.class
        );
    }

    public CompletableFuture<Board> completeSubTask(String boardId, String cardId, String subTaskId) {
        return apiClient.post("/app/v1/boards/" + boardId + "/cards/" + cardId + "/subtasks/" + subTaskId + "/complete", null, Board.class);
    }

    public CompletableFuture<Board> uncompleteSubTask(String boardId, String cardId, String subTaskId) {
        return apiClient.post("/app/v1/boards/" + boardId + "/cards/" + cardId + "/subtasks/" + subTaskId + "/uncomplete", null, Board.class);
    }

    public CompletableFuture<Board> addCheckItem(String boardId, String cardId, String name) {
        return apiClient.post("/app/v1/boards/" + boardId + "/cards/" + cardId + "/check-items", Map.of("name", name), Board.class);
    }

    public CompletableFuture<Board> removeCheckItem(String boardId, String cardId, String checkItemId) {
        return apiClient.delete("/app/v1/boards/" + boardId + "/cards/" + cardId + "/check-items/" + checkItemId, Board.class);
    }

    public CompletableFuture<Board> checkItem(String boardId, String cardId, String checkItemId) {
        return apiClient.post("/app/v1/boards/" + boardId + "/cards/" + cardId + "/check-items/" + checkItemId + "/check", null, Board.class);
    }

    public CompletableFuture<Board> uncheckItem(String boardId, String cardId, String checkItemId) {
        return apiClient.post("/app/v1/boards/" + boardId + "/cards/" + cardId + "/check-items/" + checkItemId + "/uncheck", null, Board.class);
    }

    public CompletableFuture<Board> addTag(String boardId, String name, String colorHex) {
        AddTagRequest request = new AddTagRequest(name, colorHex);
        return apiClient.post("/app/v1/boards/" + boardId + "/tags", request, Board.class);
    }

    public CompletableFuture<Tag[]> getTags(String boardId) {
        return apiClient.get("/app/v1/boards/" + boardId + "/tags", Tag[].class);
    }

    public CompletableFuture<Board> removeTag(String boardId, String tagId) {
        return apiClient.delete("/app/v1/boards/" + boardId + "/tags/" + tagId, Board.class);
    }

    public CompletableFuture<Board> renameTag(String boardId, String tagId, String newName) {
        return apiClient.put("/app/v1/boards/" + boardId + "/tags/" + tagId + "/name", new RenameTagRequest(newName), Board.class);
    }

    public CompletableFuture<Board> recolorTag(String boardId, String tagId, String newColorHex) {
        return apiClient.put("/app/v1/boards/" + boardId + "/tags/" + tagId + "/color", new RecolorTagRequest(newColorHex), Board.class);
    }

    public CompletableFuture<Board> addTagToCard(String boardId, String cardId, String tagId) {
        return apiClient.post("/app/v1/boards/" + boardId + "/cards/" + cardId + "/tags/" + tagId, null, Board.class);
    }

    public CompletableFuture<Board> removeTagFromCard(String boardId, String cardId, String tagId) {
        return apiClient.delete("/app/v1/boards/" + boardId + "/cards/" + cardId + "/tags/" + tagId, Board.class);
    }

    public CompletableFuture<HistoryPageResponse> getBoardHistoryPage(String boardId, int page, int size, String sortField, String sortDir) {
        String safeField = (sortField == null || sortField.isBlank()) ? "occurredAt" : sortField;
        String safeDir = "asc".equalsIgnoreCase(sortDir) ? "asc" : "desc";
        String endpoint = "/app/v1/boards/" + boardId
                + "/history?page=" + Math.max(page, 0)
                + "&size=" + Math.max(size, 1)
                + "&sort=" + safeField + "," + safeDir;
        return apiClient.get(endpoint, HistoryPageResponse.class);
    }

    public CompletableFuture<TaggedCard[]> getCardsByTag(String boardId, String tagId) {
        return apiClient.get("/app/v1/boards/" + boardId + "/tags/" + tagId + "/cards", TaggedCard[].class);
    }

    public CompletableFuture<Board> joinBoard(String code) {
        return apiClient.post("/app/v1/boards/join", Map.of("code", code), Board.class);
    }

    public CompletableFuture<Void> inviteByEmail(String boardId, String email) {
        return apiClient.post("/app/v1/boards/" + boardId + "/members/invite", Map.of("email", email), Void.class);
    }

    public CompletableFuture<Board> removeMember(String boardId, String targetUserId) {
        return apiClient.delete("/app/v1/boards/" + boardId + "/members/" + targetUserId, Board.class);
    }

    public CompletableFuture<Board> changeMemberRole(String boardId, String targetUserId, String newRole) {
        return apiClient.put("/app/v1/boards/" + boardId + "/members/" + targetUserId + "/role", Map.of("role", newRole), Board.class);
    }
}

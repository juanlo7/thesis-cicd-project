package es.umu.fium.pds.flowboard.client.model.service;
import es.umu.fium.pds.flowboard.client.core.Api.ApiClient;

//Inyección manual de dependencias con esta factoría de servicios
public class ServiceFactory {

    private static AuthService authService;
    private static BoardService boardService;
    private static ApiClient apiClient;

    public static AuthService getAuthService() {
        if (authService == null) {
            if(apiClient==null){
                apiClient = new ApiClient();
            }
            authService = new AuthService(apiClient);
        }
        return authService;
    }

    public static BoardService getBoardService() {
        if (boardService == null) {
            if(apiClient==null){
                apiClient = new ApiClient();
            }
            boardService = new BoardService(apiClient);
        }
        return boardService;
    }
}

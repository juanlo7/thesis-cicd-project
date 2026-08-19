package es.umu.fium.pds.flowboard.client.model.service;

import es.umu.fium.pds.flowboard.client.core.Api.ApiClient;
import es.umu.fium.pds.flowboard.client.core.Api.SessionManager;
import es.umu.fium.pds.flowboard.client.model.Entities.AuthObject;
import es.umu.fium.pds.flowboard.client.model.dto.LoginRequest;
import es.umu.fium.pds.flowboard.client.model.dto.RegisterRequest;
import es.umu.fium.pds.flowboard.client.model.dto.ValidateRequest;

import java.util.concurrent.CompletableFuture;

public class AuthService {

    private final ApiClient apiClient;

    public AuthService(ApiClient apiClient){
        this.apiClient = apiClient;
    }

    /**
     * Realiza un login en el servidor
     * @param email Correo electrónico
     * @param password Contraseña
     * @return Devuelve el error obtenido o cadena vacía en caso de éxito
     */
    public CompletableFuture<String> login(String email, String password) {
        SessionManager.setUserEmail(email);
        LoginRequest request = new LoginRequest(email, password);
        return apiClient.post("/auth/login", request, AuthObject.class).thenApply(authObject -> {
            if (authObject.errorMessage() != null && !authObject.errorMessage().isEmpty()) {
                return authObject.errorMessage();
            }
            SessionManager.setRefreshToken(authObject.refreshToken());
            SessionManager.setAccessToken(authObject.accessToken());
            return "";
        }).exceptionally(ex -> {
            return ex.getMessage();
        });
    }

    /**
     * Realiza un registro en el servidor
     * @param username Nombre de usuario
     * @param password Contraseña
     * @param email Correo electrónico
     * @return Devuelve el error obtenido o cadena vacía en caso de éxito
     */
    public CompletableFuture<String> register(String username, String password, String email) {
        SessionManager.setUserEmail(email);
        RegisterRequest registerRequest = new RegisterRequest(username, email, password);
        return apiClient.post("/auth/register", registerRequest, String.class).thenApply(response -> {
            return response;
        }).exceptionally(Throwable::getMessage);
    }

    public CompletableFuture<String> validate(String code){
        ValidateRequest request = new ValidateRequest(code, SessionManager.getUserEmail());
        return apiClient.post("/auth/validate", request, AuthObject.class).thenApply(authObject -> {
            if (authObject.errorMessage() != null && !authObject.errorMessage().isEmpty()) {
                return authObject.errorMessage();
            }
            SessionManager.setRefreshToken(authObject.refreshToken());
            SessionManager.setAccessToken(authObject.accessToken());
            return "";
        }).exceptionally(Throwable::getMessage);
    }

    public CompletableFuture<Boolean> checkAutoLogin() {
        return apiClient.refreshSession();
    }
}

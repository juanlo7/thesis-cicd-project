package es.umu.fium.pds.flowboard.client.model.service;

import es.umu.fium.pds.flowboard.client.core.Api.ApiClient;
import es.umu.fium.pds.flowboard.client.core.Api.SessionManager;
import es.umu.fium.pds.flowboard.client.model.Entities.AuthObject;
import es.umu.fium.pds.flowboard.client.model.dto.LoginRequest;
import es.umu.fium.pds.flowboard.client.model.dto.RegisterRequest;
import es.umu.fium.pds.flowboard.client.model.dto.ValidateRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private ApiClient apiClient;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(apiClient);
        SessionManager.logout(); // Limpiar sesión entre tests
    }

    @Test
    void login_Exito_AlmacenaTokensYDevuelveVacio() {
        String email = "test@example.com";
        String password = "password";
        AuthObject mockAuthObject = new AuthObject("access-token", "refresh-token", null);

        when(apiClient.post(eq("/auth/login"), any(LoginRequest.class), eq(AuthObject.class)))
                .thenReturn(CompletableFuture.completedFuture(mockAuthObject));

        String result = authService.login(email, password).join();

        assertEquals("", result);
        assertEquals("access-token", SessionManager.getAccessToken());
        assertEquals("refresh-token", SessionManager.getRefreshToken());
        assertEquals(email, SessionManager.getUserEmail());
    }

    @Test
    void login_ErrorDelBackend_DevuelveMensajeDeErrorYNoGuardaTokens() {
        String email = "test@example.com";
        String password = "password";
        AuthObject mockAuthObject = new AuthObject(null, null, "Credenciales inválidas");

        when(apiClient.post(eq("/auth/login"), any(LoginRequest.class), eq(AuthObject.class)))
                .thenReturn(CompletableFuture.completedFuture(mockAuthObject));

        String result = authService.login(email, password).join();

        assertEquals("Credenciales inválidas", result);
        assertNull(SessionManager.getAccessToken());
        assertNull(SessionManager.getRefreshToken());
    }

    @Test
    void register_Exito_DevuelveRespuesta() {
        String email = "test@example.com";
        String password = "password";
        String username = "testuser";

        when(apiClient.post(eq("/auth/register"), any(RegisterRequest.class), eq(String.class)))
                .thenReturn(CompletableFuture.completedFuture("Usuario registrado correctamente"));

        String result = authService.register(username, password, email).join();

        assertEquals("Usuario registrado correctamente", result);
        assertEquals(email, SessionManager.getUserEmail());
    }

    @Test
    void register_FalloExcepcion_DevuelveMensaje() {
        String email = "test@example.com";
        String password = "password";
        String username = "testuser";

        CompletableFuture<String> future = new CompletableFuture<>();
        future.completeExceptionally(new RuntimeException("Este email ya está en uso"));

        when(apiClient.post(eq("/auth/register"), any(RegisterRequest.class), eq(String.class)))
                .thenReturn(future);

        String result = authService.register(username, password, email).join();

        assertTrue(result.contains("Este email ya está en uso"));
    }

    @Test
    void validate_Exito_AlmacenaTokensYDevuelveVacio() {
        SessionManager.setUserEmail("test@example.com");
        String code = "123456";
        AuthObject mockAuthObject = new AuthObject("access-token-new", "refresh-token-new", null);

        when(apiClient.post(eq("/auth/validate"), any(ValidateRequest.class), eq(AuthObject.class)))
                .thenReturn(CompletableFuture.completedFuture(mockAuthObject));

        String result = authService.validate(code).join();

        assertEquals("", result);
        assertEquals("access-token-new", SessionManager.getAccessToken());
        assertEquals("refresh-token-new", SessionManager.getRefreshToken());
    }
}
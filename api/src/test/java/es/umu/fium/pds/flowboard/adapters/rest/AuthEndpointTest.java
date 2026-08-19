package es.umu.fium.pds.flowboard.adapters.rest;

import com.fasterxml.jackson.databind.ObjectMapper;
import es.umu.fium.pds.flowboard.adapters.rest.dto.request.auth.LoginRequest;
import es.umu.fium.pds.flowboard.adapters.rest.dto.request.auth.RegisterRequest;
import es.umu.fium.pds.flowboard.adapters.rest.dto.request.auth.ValidateRequest;
import es.umu.fium.pds.flowboard.adapters.rest.mappers.auth.TokenRestMapper;
import es.umu.fium.pds.flowboard.domain.model.auth.Token;
import es.umu.fium.pds.flowboard.domain.ports.input.auth.AuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AuthEndpointTest {

    private MockMvc mockMvc;
    private AuthService authService;
    private TokenRestMapper tokenRestMapper;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        authService = mock(AuthService.class);
        tokenRestMapper = mock(TokenRestMapper.class);
        
        AuthEndpoint endpoint = new AuthEndpoint(authService, tokenRestMapper);
        
        mockMvc = MockMvcBuilders.standaloneSetup(endpoint).build();
        objectMapper = new ObjectMapper();
    }

    @Test
    void testRegister_Returns201() throws Exception {
        RegisterRequest request = new RegisterRequest("Juan", "juan@example.com", "pass123");
        when(authService.register("Juan", "juan@example.com", "pass123")).thenReturn(true);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(content().string("\"Usuario registrado correctamente\""));
    }

    @Test
    void testRegister_Returns403_WhenFails() throws Exception {
        RegisterRequest request = new RegisterRequest("Juan", "juan@example.com", "pass123");
        when(authService.register("Juan", "juan@example.com", "pass123")).thenReturn(false);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden())
                .andExpect(content().string("\"No se ha podido registrar el usuario\""));
    }

    @Test
    void testValidate_Returns200_WithTokens() throws Exception {
        ValidateRequest request = new ValidateRequest("123456", "juan@example.com");
        Token mockToken = new Token("access", "refresh");
        es.umu.fium.pds.flowboard.adapters.rest.dto.response.auth.TokenResponseDTO mockResponseDTO = 
                new es.umu.fium.pds.flowboard.adapters.rest.dto.response.auth.TokenResponseDTO("access", "refresh", null);

        when(authService.validate("123456", "juan@example.com")).thenReturn(mockToken);
        when(tokenRestMapper.toDto(mockToken)).thenReturn(mockResponseDTO);

        mockMvc.perform(post("/api/auth/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.access_token").value("access"))
                .andExpect(jsonPath("$.refresh_token").value("refresh"));
    }

    @Test
    void testLogin_Returns200_WithTokens() throws Exception {
        LoginRequest request = new LoginRequest("juan@example.com", "pass123");
        Token mockToken = new Token("access", "refresh");
        es.umu.fium.pds.flowboard.adapters.rest.dto.response.auth.TokenResponseDTO mockResponseDTO = 
                new es.umu.fium.pds.flowboard.adapters.rest.dto.response.auth.TokenResponseDTO("access", "refresh", null);

        when(authService.login("juan@example.com", "pass123")).thenReturn(mockToken);
        when(tokenRestMapper.toDto(mockToken)).thenReturn(mockResponseDTO);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.access_token").value("access"))
                .andExpect(jsonPath("$.refresh_token").value("refresh"));
    }

    @Test
    void testLogin_Returns403_OnException() throws Exception {
        LoginRequest request = new LoginRequest("juan@example.com", "wrongpass");

        when(authService.login("juan@example.com", "wrongpass")).thenThrow(new RuntimeException("Bad credentials"));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }
}
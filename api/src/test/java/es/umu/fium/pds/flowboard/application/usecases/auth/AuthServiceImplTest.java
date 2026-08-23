package es.umu.fium.pds.flowboard.application.usecases.auth;

import es.umu.fium.pds.flowboard.domain.exceptions.EmailNotValidException;
import es.umu.fium.pds.flowboard.domain.model.auth.AccessCode;
import es.umu.fium.pds.flowboard.domain.model.auth.Token;
import es.umu.fium.pds.flowboard.domain.model.user.User;
import es.umu.fium.pds.flowboard.domain.ports.input.auth.JwtService;
import es.umu.fium.pds.flowboard.domain.ports.output.external.MailSender;
import es.umu.fium.pds.flowboard.domain.ports.output.persistence.AccessCodeRepository;
import es.umu.fium.pds.flowboard.domain.ports.output.persistence.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AuthServiceImplTest {

    private UserRepository userRepository;
    private PasswordEncoder passwordEncoder;
    private JwtService jwtService;
    private AuthenticationManager authenticationManager;
    private MailSender mockMailSender;
    private AccessCodeRepository mockAccessCodeRepository;

    private AuthServiceImpl authService;

    private User mockUser;
    private final String testEmail = "test@example.com";
    private final String testPassword = "password123";

    private static final int CADUCIDAD_MINUTOS = 15;

    @BeforeEach
    void setup() {
        userRepository = mock(UserRepository.class);
        passwordEncoder = mock(PasswordEncoder.class);
        jwtService = mock(JwtService.class);
        authenticationManager = mock(AuthenticationManager.class);
        mockUser = mock(User.class);
        mockMailSender = mock(MailSender.class);
        mockAccessCodeRepository = mock(AccessCodeRepository.class);

        // La caducidad del codigo entra ahora por el constructor, de modo que la prueba la fija
        // explicitamente en lugar de heredar la del fichero de configuracion.
        authService = new AuthServiceImpl(userRepository, passwordEncoder, jwtService,
                authenticationManager, mockMailSender, mockAccessCodeRepository, CADUCIDAD_MINUTOS);
    }

    // Los caminos correctos.

    @Test
    void registrar_un_usuario_nuevo_deberia_guardarlo_y_enviarle_el_codigo() {
        when(userRepository.existsByEmail(testEmail)).thenReturn(false);
        when(passwordEncoder.encode(testPassword)).thenReturn("encodedPass");

        boolean result = authService.register("TestUser", testEmail, testPassword);

        assertTrue(result, "El registro debe devolver true");
        verify(userRepository, times(1)).save(any(User.class));
        verify(mockAccessCodeRepository, times(1)).save(any(AccessCode.class));
        verify(mockMailSender, times(1)).sendAccessCode(any(AccessCode.class));
    }

    @Test
    void registrar_a_quien_no_valido_todavia_deberia_reenviarle_el_codigo_sin_duplicarlo() {
        when(userRepository.existsByEmail(testEmail)).thenReturn(true);
        when(mockUser.isValidated()).thenReturn(false);
        when(userRepository.findByEmail(testEmail)).thenReturn(mockUser);

        boolean result = authService.register("TestUser", testEmail, testPassword);

        assertTrue(result, "El registro debe devolver true");
        verify(userRepository, never()).save(any(User.class));
        verify(mockAccessCodeRepository, times(1)).save(any(AccessCode.class));
        verify(mockMailSender, times(1)).sendAccessCode(any(AccessCode.class));
    }

    @Test
    void validar_el_codigo_correcto_deberia_devolver_los_tokens_y_marcar_al_usuario() {
        String testCode = "ABC";
        AccessCode accessCode = new AccessCode(testEmail, testCode, LocalDateTime.now().plusMinutes(5));
        
        when(userRepository.findByEmail(testEmail)).thenReturn(mockUser);
        when(mockAccessCodeRepository.findLatestByEmail(testEmail)).thenReturn(accessCode);
        when(jwtService.generateAccessToken(mockUser)).thenReturn("access-token");
        when(jwtService.generateRefreshToken(mockUser)).thenReturn("refresh-token");

        Token token = authService.validate(testCode, testEmail);

        assertAll("Validación de tokens generados en validate",
                () -> assertNotNull(token),
                () -> assertEquals("access-token", token.accessToken()),
                () -> assertEquals("refresh-token", token.refreshToken())
        );
        verify(mockUser, times(1)).valdiateUser();
        verify(userRepository, times(1)).save(mockUser);
        verify(mockAccessCodeRepository, times(1)).delete(accessCode);
    }

    @Test
    void iniciar_sesion_con_credenciales_correctas_deberia_devolver_los_tokens() {
        when(userRepository.findByEmail(testEmail)).thenReturn(mockUser);
        when(jwtService.generateAccessToken(mockUser)).thenReturn("access-token");
        when(jwtService.generateRefreshToken(mockUser)).thenReturn("refresh-token");

        Token token = authService.login(testEmail, testPassword);

        assertAll("Validación de tokens generados en login",
                () -> assertNotNull(token),
                () -> assertEquals("access-token", token.accessToken()),
                () -> assertEquals("refresh-token", token.refreshToken())
        );
        verify(authenticationManager, times(1)).authenticate(any(UsernamePasswordAuthenticationToken.class));
    }

    @Test
    void refrescar_con_un_token_valido_deberia_devolver_tokens_nuevos() {
        String validAuthHeader = "Bearer valid-refresh-token";
        String extractedToken = "valid-refresh-token";

        when(jwtService.extractEmail(extractedToken)).thenReturn(testEmail);
        when(userRepository.findByEmail(testEmail)).thenReturn(mockUser);
        when(jwtService.isValidToken(extractedToken, mockUser)).thenReturn(true);
        when(jwtService.generateAccessToken(mockUser)).thenReturn("new-access");
        when(jwtService.generateRefreshToken(mockUser)).thenReturn("new-refresh");

        Token token = authService.refreshToken(validAuthHeader);

        assertAll("Validación de refresco exitoso",
                () -> assertNotNull(token),
                () -> assertEquals("new-access", token.accessToken()),
                () -> assertEquals("new-refresh", token.refreshToken())
        );
    }

    // ==========================================
    // Los caminos de error del refresco de token.
    // ==========================================

    @Test
    void lanza_excepcion_si_el_usuario_ya_estaba_validado() {
        when(userRepository.existsByEmail(testEmail)).thenReturn(true);
        when(mockUser.isValidated()).thenReturn(true);
        when(userRepository.findByEmail(testEmail)).thenReturn(mockUser);

        EmailNotValidException exception = assertThrows(EmailNotValidException.class, () -> {
            authService.register("TestUser", testEmail, testPassword);
        });

        assertEquals("Este email ya está en uso", exception.getMessage());
        verify(userRepository, never()).save(any(User.class));
        verify(mockAccessCodeRepository, never()).save(any(AccessCode.class));
        verify(mockMailSender, never()).sendAccessCode(any(AccessCode.class));
    }

    @Test
    void lanza_excepcion_si_el_codigo_no_coincide() {
        String correctCode = "ABC";
        String wrongCode = "XYZ";
        AccessCode accessCode = new AccessCode(testEmail, correctCode, LocalDateTime.now().plusMinutes(5));
        
        when(userRepository.findByEmail(testEmail)).thenReturn(mockUser);
        when(mockAccessCodeRepository.findLatestByEmail(testEmail)).thenReturn(accessCode);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            authService.validate(wrongCode, testEmail);
        });

        assertEquals("Código inválido", exception.getMessage());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void lanza_excepcion_si_el_codigo_ha_caducado() {
        String testCode = "ABC";
        // Simulamos un código expirado creándolo en el pasado
        AccessCode accessCode = new AccessCode(testEmail, testCode, LocalDateTime.now().minusMinutes(5));
        
        when(userRepository.findByEmail(testEmail)).thenReturn(mockUser);
        when(mockAccessCodeRepository.findLatestByEmail(testEmail)).thenReturn(accessCode);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            authService.validate(testCode, testEmail);
        });

        assertEquals("Código inválido", exception.getMessage());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void lanza_excepcion_si_las_credenciales_no_son_correctas() {
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        assertThrows(BadCredentialsException.class, () -> {
            authService.login(testEmail, "badPassword");
        });

        verify(userRepository, never()).findByEmail(anyString());
        verify(jwtService, never()).generateAccessToken(any());
    }

    @Test
    void lanza_excepcion_si_la_cabecera_de_refresco_es_nula() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            authService.refreshToken(null);
        });
        assertEquals("Not a bearer token provided to refresh!!", exception.getMessage());
    }

    @Test
    void lanza_excepcion_si_la_cabecera_de_refresco_no_lleva_bearer() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            authService.refreshToken("TokenInvalidoSinBearer");
        });
        assertEquals("Not a bearer token provided to refresh!!", exception.getMessage());
    }

    @Test
    void lanza_excepcion_si_el_token_de_refresco_no_lleva_correo() {
        String tokenWithoutEmail = "Bearer token-sin-email";
        when(jwtService.extractEmail("token-sin-email")).thenReturn(null);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            authService.refreshToken(tokenWithoutEmail);
        });
        assertEquals("User on token provided to refresh not found", exception.getMessage());
    }

    @Test
    void lanza_excepcion_si_el_token_de_refresco_no_vale_para_ese_usuario() {
        String invalidTokenHeader = "Bearer token-caducado";
        String extractedToken = "token-caducado";

        when(jwtService.extractEmail(extractedToken)).thenReturn(testEmail);
        when(userRepository.findByEmail(testEmail)).thenReturn(mockUser);
        when(jwtService.isValidToken(extractedToken, mockUser)).thenReturn(false);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            authService.refreshToken(invalidTokenHeader);
        });
        assertEquals("The token provided is not valid!!!", exception.getMessage());
    }
}
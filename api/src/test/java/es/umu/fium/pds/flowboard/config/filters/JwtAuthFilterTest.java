package es.umu.fium.pds.flowboard.config.filters;

import es.umu.fium.pds.flowboard.domain.model.user.User;
import es.umu.fium.pds.flowboard.domain.ports.input.auth.JwtService;
import es.umu.fium.pds.flowboard.domain.ports.output.persistence.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;

import java.io.IOException;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class JwtAuthFilterTest {

    // Dependencias del filtro
    private JwtService jwtService;
    private UserDetailsService userDetailsService;
    private UserRepository userRepository;

    // Dependencias de la petición HTTP
    private HttpServletRequest request;
    private HttpServletResponse response;
    private FilterChain filterChain;

    // El filtro a probar
    private JwtAuthFilter jwtAuthFilter;

    // Objetos de prueba
    private User mockUser;
    private UserDetails mockUserDetails;
    private final String testEmail = "test@example.com";
    private final String validToken = "tokenValido123";

    @BeforeEach
    void setup() {
        // 1. Instanciación manual de Mocks (Pág 27)
        jwtService = mock(JwtService.class);
        userDetailsService = mock(UserDetailsService.class);
        userRepository = mock(UserRepository.class);

        request = mock(HttpServletRequest.class);
        response = mock(HttpServletResponse.class);
        filterChain = mock(FilterChain.class);

        mockUser = mock(User.class);
        mockUserDetails = mock(UserDetails.class);

        // 2. Inyección manual (Pág 25)
        jwtAuthFilter = new JwtAuthFilter(jwtService, userDetailsService, userRepository);

        // Asegurarnos de que el contexto de seguridad está limpio antes de cada test
        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void tearDown() {
        // Limpiar después de cada test para evitar que un test contamine a otro
        SecurityContextHolder.clearContext();
    }

    // ==========================================
    // PRUEBAS DE CAJA NEGRA: CLASE VÁLIDA (Pág 15)
    // ==========================================

    @Test
    void testDoFilter_ClaseValida_TokenCorrectoAutenticaUsuario() throws ServletException, IOException {
        // Arrange
        when(request.getServletPath()).thenReturn("/api/recurso-protegido");
        when(request.getHeader(HttpHeaders.AUTHORIZATION)).thenReturn("Bearer " + validToken);

        when(jwtService.extractEmail(validToken)).thenReturn(testEmail);
        when(userRepository.findByEmail(testEmail)).thenReturn(mockUser);
        when(jwtService.isValidToken(validToken, mockUser)).thenReturn(true);

        when(userDetailsService.loadUserByUsername(testEmail)).thenReturn(mockUserDetails);
        when(mockUserDetails.getAuthorities()).thenReturn(Collections.emptyList());

        // Act
        // Llamamos a doFilter (heredado de OncePerRequestFilter) que invoca doFilterInternal
        jwtAuthFilter.doFilter(request, response, filterChain);

        // Assert
        // Verificamos que el usuario se ha guardado en el contexto de Spring Security (Pág 10)
        assertNotNull(SecurityContextHolder.getContext().getAuthentication());
        assertEquals(mockUserDetails, SecurityContextHolder.getContext().getAuthentication().getPrincipal());

        // Verificamos que la petición continúa su flujo (Pág 27)
        verify(filterChain, times(1)).doFilter(request, response);
    }

    // ==========================================
    // PRUEBAS DE CAJA NEGRA: CLASES INVÁLIDAS / ALTERNATIVAS
    // Para conseguir el 100% de cobertura en JaCoCo (Pág 21)
    // ==========================================

    @Test
    void testDoFilter_ClaseInvalida_RutaAuthIgnoraFiltro() throws ServletException, IOException {
        // Arrange
        when(request.getServletPath()).thenReturn("/api/auth/login");

        // Act
        jwtAuthFilter.doFilter(request, response, filterChain);

        // Assert
        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(filterChain, times(1)).doFilter(request, response);
        // Comprobamos que no se intentó extraer el header
        verify(request, never()).getHeader(HttpHeaders.AUTHORIZATION);
    }

    @Test
    void testDoFilter_ClaseInvalida_SinCabeceraAuthorization() throws ServletException, IOException {
        // Arrange
        when(request.getServletPath()).thenReturn("/api/recurso-protegido");
        when(request.getHeader(HttpHeaders.AUTHORIZATION)).thenReturn(null);

        // Act
        jwtAuthFilter.doFilter(request, response, filterChain);

        // Assert
        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(filterChain, times(1)).doFilter(request, response);
        verify(jwtService, never()).extractEmail(anyString());
    }

    @Test
    void testDoFilter_ClaseInvalida_CabeceraSinBearer() throws ServletException, IOException {
        // Arrange
        when(request.getServletPath()).thenReturn("/api/recurso-protegido");
        when(request.getHeader(HttpHeaders.AUTHORIZATION)).thenReturn("Basic credenciales123");

        // Act
        jwtAuthFilter.doFilter(request, response, filterChain);

        // Assert
        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(filterChain, times(1)).doFilter(request, response);
        verify(jwtService, never()).extractEmail(anyString());
    }

    @Test
    void testDoFilter_ClaseInvalida_TokenSinEmail() throws ServletException, IOException {
        // Arrange
        when(request.getServletPath()).thenReturn("/api/recurso-protegido");
        when(request.getHeader(HttpHeaders.AUTHORIZATION)).thenReturn("Bearer " + validToken);

        when(jwtService.extractEmail(validToken)).thenReturn(null);

        // Act
        jwtAuthFilter.doFilter(request, response, filterChain);

        // Assert
        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(filterChain, times(1)).doFilter(request, response);
        verify(userRepository, never()).findByEmail(anyString());
    }

    @Test
    void testDoFilter_ClaseInvalida_TokenInvalidoOExpirado() throws ServletException, IOException {
        // Arrange
        when(request.getServletPath()).thenReturn("/api/recurso-protegido");
        when(request.getHeader(HttpHeaders.AUTHORIZATION)).thenReturn("Bearer " + validToken);

        when(jwtService.extractEmail(validToken)).thenReturn(testEmail);
        when(userRepository.findByEmail(testEmail)).thenReturn(mockUser);

        // Simulamos que el token no es válido
        when(jwtService.isValidToken(validToken, mockUser)).thenReturn(false);

        // Act
        jwtAuthFilter.doFilter(request, response, filterChain);

        // Assert
        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(filterChain, times(1)).doFilter(request, response);
        // Nos aseguramos de que no se intentó cargar el usuario en Spring Security
        verify(userDetailsService, never()).loadUserByUsername(anyString());
    }
}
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
        // Mocks e inyección manuales: el filtro se construye a mano para no arrancar Spring.
        jwtService = mock(JwtService.class);
        userDetailsService = mock(UserDetailsService.class);
        userRepository = mock(UserRepository.class);

        request = mock(HttpServletRequest.class);
        response = mock(HttpServletResponse.class);
        filterChain = mock(FilterChain.class);

        mockUser = mock(User.class);
        mockUserDetails = mock(UserDetails.class);

        jwtAuthFilter = new JwtAuthFilter(jwtService, userDetailsService, userRepository);

        // Asegurarnos de que el contexto de seguridad está limpio antes de cada test
        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void tearDown() {
        // Limpiar después de cada test para evitar que un test contamine a otro
        SecurityContextHolder.clearContext();
    }

    // El camino en el que el filtro sí autentica.

    @Test
    void un_token_correcto_deberia_autenticar_al_usuario() throws ServletException, IOException {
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
        // El usuario tiene que quedar en el contexto de Spring Security.
        assertNotNull(SecurityContextHolder.getContext().getAuthentication());
        assertEquals(mockUserDetails, SecurityContextHolder.getContext().getAuthentication().getPrincipal());

        // Y la petición debe seguir su curso.
        verify(filterChain, times(1)).doFilter(request, response);
    }

    // Los caminos en los que la petición queda sin autenticar. Ninguno lanza excepción: eso es lo
    // que permite que las reglas de autorización respondan 401 y el frontend distinga una sesión
    // caducada de un problema de permisos.

    @Test
    void las_rutas_de_autenticacion_deberian_saltarse_el_filtro() throws ServletException, IOException {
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
    void sin_cabecera_de_autorizacion_la_peticion_queda_sin_autenticar() throws ServletException, IOException {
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
    void una_cabecera_sin_bearer_deja_la_peticion_sin_autenticar() throws ServletException, IOException {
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
    void un_token_sin_correo_deja_la_peticion_sin_autenticar() throws ServletException, IOException {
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
    void un_token_invalido_o_caducado_deja_la_peticion_sin_autenticar() throws ServletException, IOException {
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
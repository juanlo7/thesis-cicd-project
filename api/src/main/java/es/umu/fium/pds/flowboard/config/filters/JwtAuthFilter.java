package es.umu.fium.pds.flowboard.config.filters;

import es.umu.fium.pds.flowboard.config.SecurityConfig;
import es.umu.fium.pds.flowboard.domain.model.user.User;
import es.umu.fium.pds.flowboard.domain.ports.input.auth.JwtService;
import es.umu.fium.pds.flowboard.domain.ports.output.persistence.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.jspecify.annotations.NonNull;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

//Este filtro se ejecuta una vez por cada request hecha
@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserDetailsService userDetailsService;
    private final UserRepository userRepository;

    public JwtAuthFilter(JwtService jwtService, UserDetailsService userDetailsService, UserRepository userRepository){
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
        this.userRepository = userRepository;
    }

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
            ) throws ServletException, IOException {

        if(request.getServletPath().contains("/auth")){ //No aplicar el filtro en auth, el usuario no tiene por qué tener ningún token
            filterChain.doFilter(request, response);
            return;
        }

        String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
        if(authHeader==null || !authHeader.startsWith("Bearer ")){
            filterChain.doFilter(request, response);
            return;
        }

        String jwtToken = authHeader.substring(7);

        //Un token caducado, manipulado o de un usuario ya inexistente hace que la librería JWT (o
        //la búsqueda del usuario) lance una excepción. Si se deja propagar, el cliente recibe un
        //500 y nunca puede distinguir "sesión caducada" de "error del servidor". Capturándola aquí
        //la petición sigue sin autenticar y son las reglas de autorización las que responden 401,
        //que es lo que el frontend necesita para limpiar la sesión y redirigir al login.
        String emailStr;
        try {
            emailStr = jwtService.extractEmail(jwtToken);
            if(emailStr == null){
                filterChain.doFilter(request, response);
                return;
            }
            User user = userRepository.findByEmail(emailStr);
            if(!jwtService.isValidToken(jwtToken, user)){
                filterChain.doFilter(request, response);
                return;
            }
        } catch (RuntimeException ex) {
            logger.debug("Token JWT rechazado: " + ex.getMessage());
            filterChain.doFilter(request, response);
            return;
        }

        UserDetails userDetails = this.userDetailsService.loadUserByUsername(emailStr);

        //Inyectamos nuestro usuario dentro del contexto de spring security dándole ciertos detalles a spring security sobre él
        UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                userDetails,
                null,
                userDetails.getAuthorities()
        );
        authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
        SecurityContextHolder.getContext().setAuthentication(authToken);

        filterChain.doFilter(request, response);

    }

}

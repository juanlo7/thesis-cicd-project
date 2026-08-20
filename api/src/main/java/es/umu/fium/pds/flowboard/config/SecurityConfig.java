package es.umu.fium.pds.flowboard.config;


import es.umu.fium.pds.flowboard.config.filters.JwtAuthFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpStatus;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;
    private final AuthenticationProvider authenticationProvider;

    public SecurityConfig(JwtAuthFilter jwtAuthFilter, AuthenticationProvider authenticationProvider) {
        this.jwtAuthFilter = jwtAuthFilter;
        this.authenticationProvider = authenticationProvider;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(req ->
                        req.requestMatchers(
                                        "/api/auth/**",
                                        "/v3/api-docs/**",
                                        "/swagger-ui/**",
                                        "/swagger-ui.html"
                                ).permitAll() //Cualquier intento de autentificarse debe de estar permitido a t0do el mundo
                                //El health check lo consulta el pipeline tras cada despliegue, sin credenciales.
                                .requestMatchers("/actuator/health/**").permitAll()
                                //El resto de Actuator (metricas incluidas) NO puede quedar abierto:
                                //sin esta regla lo absorberia el .anyRequest().permitAll() de abajo.
                                .requestMatchers("/actuator/**").authenticated()
                                .requestMatchers("/api/**").authenticated() //El resto de la API sí requiere autenticación
                                //Todo lo que no es API son los recursos estáticos de la SPA
                                //(index.html, /assets/**, favicon) y las rutas del enrutador de
                                //cliente, que el navegador pide antes de tener sesión.
                                .anyRequest().permitAll()
                )
                //Sin punto de entrada explícito, Spring Security responde 403 a una petición sin
                //token, indistinguible de un 403 de permisos sobre un tablero. Con esto, 401
                //significa "sesión inválida" y 403 significa "sin permisos", que es lo que
                //necesita el interceptor del frontend para decidir si redirige al login.
                .exceptionHandling(ex -> ex.authenticationEntryPoint(
                        new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)) //Jwt no maneja estado de sesiones
                .authenticationProvider(this.authenticationProvider) //Definido en AppConfig
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class); //Filtro que valida los jwt
        return http.build();
    }

}

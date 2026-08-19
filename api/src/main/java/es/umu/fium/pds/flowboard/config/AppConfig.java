package es.umu.fium.pds.flowboard.config;

import es.umu.fium.pds.flowboard.domain.model.user.User;
import es.umu.fium.pds.flowboard.domain.ports.output.persistence.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class AppConfig {

    private final UserRepository userRepository;

    public AppConfig(UserRepository userRepository){
        this.userRepository = userRepository;
    }

    //Utilizaremos el BCryptPassword encoder como codificador de contraseñas dentro de nuestro proyecto
    @Bean
    public PasswordEncoder passwordEncoder(){
        return new BCryptPasswordEncoder();
    }

    //Hay que indicarle a spring security de qué forma puede obtener los usuarios en nuestra aplicación para poder auytentificarlos, en este caso, accediendo a la bbdd y recuperándolos por su email
    //Este mét0do se llama de forma opaca a nosotros, lo utiliza spring security en sus mét0dos internos
    @Bean
    public UserDetailsService userDetailsService() {
        return username -> {
            User user = userRepository.findByEmail(username);
            //Spring security necesita un User pero de su arquitectura, no de la nuestra, por lo que hay que decirle como a través de un nombre, en este caso email, puede conseguir un usuario de su core. (Primero recupera un usuario nuestro de bbdd y luego se mapea a un usuario de su core)
            return org.springframework.security.core.userdetails.User.builder()
                    .username(user.getEmail().getValue())
                    .password(user.getPasswordHash())
                    .build();
        };
    }


    //Hay que indicarle a Spring Security como puede autentificar un usuario cuando llamemos a "Authenticate"
    //Utilizamos tanto el userDetailsService para indicarle como conseguir un usuario como el tipo de password encoder que usamos para que pueda validar la contraseña
    @Bean
    public AuthenticationProvider authenticationProvider(){
        DaoAuthenticationProvider authenticationProvider = new DaoAuthenticationProvider(userDetailsService()); //Por usuario y contraseña
        authenticationProvider.setPasswordEncoder(passwordEncoder());
        return authenticationProvider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

}

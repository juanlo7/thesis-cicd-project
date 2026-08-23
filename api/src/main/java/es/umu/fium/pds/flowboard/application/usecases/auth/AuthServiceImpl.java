package es.umu.fium.pds.flowboard.application.usecases.auth;

import es.umu.fium.pds.flowboard.domain.exceptions.EmailNotValidException;
import es.umu.fium.pds.flowboard.domain.model.auth.AccessCode;
import es.umu.fium.pds.flowboard.domain.model.auth.Token;
import es.umu.fium.pds.flowboard.domain.model.user.User;
import es.umu.fium.pds.flowboard.domain.ports.input.auth.AuthService;
import es.umu.fium.pds.flowboard.domain.ports.input.auth.JwtService;
import es.umu.fium.pds.flowboard.domain.ports.output.external.MailSender;
import es.umu.fium.pds.flowboard.domain.ports.output.persistence.AccessCodeRepository;
import es.umu.fium.pds.flowboard.domain.ports.output.persistence.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.LocalDateTime;

import static org.hibernate.annotations.UuidGenerator.Style.RANDOM;

@Service
public class AuthServiceImpl implements AuthService {


    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final MailSender mailSender;
    private final AccessCodeRepository accessCodeRepository;

    private final AuthenticationManager authenticationManager;

    //Objetos para generar códigos aleatorios para enviar al correo (alfabeto permitido y un generador random)
    private static final String ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final int codeExpiration;

    public AuthServiceImpl(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService, AuthenticationManager authenticationManager, MailSender mailSender, AccessCodeRepository accessCodeRepository,
                           @Value("${app.security.email.code-expiration}") int codeExpiration){
        this.codeExpiration = codeExpiration;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.authenticationManager = authenticationManager;
        this.mailSender = mailSender;
        this.accessCodeRepository = accessCodeRepository;
    }

    @Override
    public boolean register(String userName, String emailStr, String password){
        if(userRepository.existsByEmail(emailStr) && userRepository.findByEmail(emailStr).isValidated()){
            throw new EmailNotValidException("Este email ya está en uso");
        }

        boolean existsWithoutValdiation = userRepository.existsByEmail(emailStr) && !userRepository.findByEmail(emailStr).isValidated();
        //Guardamos el usuario en bbdd
        if(!existsWithoutValdiation){
            //Creamos el usuario cifrando su contraseña primero
            User user = new User(userName, emailStr, passwordEncoder.encode(password), false);
            userRepository.save(user);
        }

        //Generamos el código y se lo enviamos al email
        String codeStr = generateRandomCode();
        AccessCode code = new AccessCode(emailStr, codeStr, LocalDateTime.now().plusMinutes(codeExpiration));
        accessCodeRepository.save(code);
        mailSender.sendAccessCode(code);
        return true;
        /**
        String accessToken = jwtService.generateAccessToken(user);
        String refreshToken = jwtService.generateRefreshToken(user);
        return new Token(accessToken, refreshToken);
         */
    }

    @Override
    public Token validate(String code, String email){
        User user = userRepository.findByEmail(email);
        AccessCode accessCode = accessCodeRepository.findLatestByEmail(email);
        if(accessCode.isValid() && accessCode.getCode().equals(code)){
            user.valdiateUser();
            userRepository.save(user);
            accessCodeRepository.delete(accessCode);
            String accessToken = jwtService.generateAccessToken(user);
            String refreshToken = jwtService.generateRefreshToken(user);
            return new Token(accessToken, refreshToken);
        }
        else{
            throw new IllegalArgumentException("Código inválido");
        }
    }

    @Override
    public Token login(String emailStr, String password){
        //Mirar los comentarios de appConfig para ver cómo sabe spring security autentificar un usuario nuestro
        this.authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        emailStr,
                        password
                )
        );
        //Si falla el authenticate no se ejecutan las siguientes líneas
        User user = userRepository.findByEmail(emailStr);
        String accessToken = jwtService.generateAccessToken(user);
        String refreshToken = jwtService.generateRefreshToken(user);
        return new Token(accessToken, refreshToken);
    }

    @Override
    public Token refreshToken(String authHeader){
        if(authHeader == null || !authHeader.startsWith("Bearer ")){
            throw new IllegalArgumentException("Not a bearer token provided to refresh!!");
        }
        String refreshToken = authHeader.substring(7);
        String userEmail = jwtService.extractEmail(refreshToken);

        if(userEmail == null){
            throw new IllegalArgumentException("User on token provided to refresh not found");
        }

        User user = userRepository.findByEmail(userEmail);

        if(!jwtService.isValidToken(refreshToken, user)){
            throw new IllegalArgumentException("The token provided is not valid!!!");
        }

        return new Token(jwtService.generateAccessToken(user), jwtService.generateRefreshToken(user));
    }

    public static String generateRandomCode() {
        StringBuilder code = new StringBuilder(3);
        for (int i = 0; i < 3; i++) {
            int index = RANDOM.nextInt(ALPHABET.length());
            code.append(ALPHABET.charAt(index));
        }
        return code.toString();
    }

}

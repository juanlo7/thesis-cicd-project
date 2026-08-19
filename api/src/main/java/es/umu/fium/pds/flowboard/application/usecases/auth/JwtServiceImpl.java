package es.umu.fium.pds.flowboard.application.usecases.auth;

import es.umu.fium.pds.flowboard.domain.model.user.User;
import es.umu.fium.pds.flowboard.domain.ports.input.auth.JwtService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.Map;

@Service
public class JwtServiceImpl implements JwtService {

    @Value("${app.security.jwt.secret-key}")
    private String secretKey;

    @Value("${app.security.jwt.expiration}")
    private Long accessTokenExpiration;

    @Value("${app.security.jwt.refresh-token.expiration}")
    private Long refreshTokenExpiration;

    @Override
    public String generateAccessToken(User user){
        return buildToken(user, accessTokenExpiration);
    }

    @Override
    public String generateRefreshToken(User user){
        return buildToken(user, refreshTokenExpiration);
    }

    @Override
    public String extractEmail(String token){
        return this.extractClaims(token).getSubject(); //Extraemos el subject (email en nuestro caso)
    }

    @Override
    public boolean isValidToken(String token, User user){
         String email = extractEmail(token);
         return (user.getEmail().getValue().equals(email) && !isTokenExpired(token));
    }

    private boolean isTokenExpired(String token){
        return this.extractClaims(token).getExpiration().before(new Date());
    }

    private Claims extractClaims(String token){
        return Jwts.parser()
                .verifyWith(getSignInKey()) //El parser usará esta llave
                .build()
                .parseSignedClaims(token)
                .getPayload(); //Obtenemos la información del token
    }

    //Mét0do general para construir un token cualquiera
    private String buildToken(User user, Long expiration){
        return Jwts.builder()
                .id(user.getId().toString())
                .claims(Map.of("name", user.getName()))
                .subject(user.getEmail().getValue())
                .issuedAt(new Date(System.currentTimeMillis()))
                .expiration(new Date(System.currentTimeMillis() + expiration))
                .signWith(getSignInKey())
                .compact();
    }

    private SecretKey getSignInKey() {
        byte[] keyBytes = Decoders.BASE64.decode(secretKey); //Pasamos la clave secreta a bytes
        return Keys.hmacShaKeyFor(keyBytes); //Usamos el algoritmo hmacSha para obtener una llave secreta para poder firmar los tokens
    }
}

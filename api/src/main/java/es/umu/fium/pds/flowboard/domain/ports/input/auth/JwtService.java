package es.umu.fium.pds.flowboard.domain.ports.input.auth;

import es.umu.fium.pds.flowboard.domain.model.auth.Token;
import es.umu.fium.pds.flowboard.domain.model.user.User;

public interface JwtService {
    String generateAccessToken(User user);
    String generateRefreshToken(User user);
    String extractEmail(String token);
    boolean isValidToken(String token, User user);
}

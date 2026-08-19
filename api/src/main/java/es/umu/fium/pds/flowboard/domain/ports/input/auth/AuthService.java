package es.umu.fium.pds.flowboard.domain.ports.input.auth;

import es.umu.fium.pds.flowboard.domain.model.auth.Token;

public interface AuthService {
    boolean register(String userName, String emailStr, String password);
    Token validate(String code, String email);
    Token login(String emailStr, String password);
    Token refreshToken(String authHeader);
}

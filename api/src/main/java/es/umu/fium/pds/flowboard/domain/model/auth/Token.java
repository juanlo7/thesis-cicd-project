package es.umu.fium.pds.flowboard.domain.model.auth;

public record Token(
    String accessToken, String refreshToken
) {
}

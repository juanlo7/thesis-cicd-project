package es.umu.fium.pds.flowboard.adapters.rest.mappers.auth;


import es.umu.fium.pds.flowboard.adapters.rest.dto.response.auth.TokenResponseDTO;
import es.umu.fium.pds.flowboard.domain.model.auth.Token;
import org.springframework.stereotype.Component;

@Component
public class TokenRestMapper {
    public TokenResponseDTO toDto(Token token){
        return new TokenResponseDTO(token.accessToken(), token.refreshToken(), null);
    }
}

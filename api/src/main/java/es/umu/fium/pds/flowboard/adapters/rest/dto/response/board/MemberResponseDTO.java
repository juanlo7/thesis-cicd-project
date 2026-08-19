package es.umu.fium.pds.flowboard.adapters.rest.dto.response.board;

public record MemberResponseDTO(
        String userId,
        String name,
        String email,
        String role
) {
}

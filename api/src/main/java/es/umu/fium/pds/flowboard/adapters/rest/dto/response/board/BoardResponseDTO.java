package es.umu.fium.pds.flowboard.adapters.rest.dto.response.board;

import java.util.List;

public record BoardResponseDTO(
        String id,
        String name,
        String state,
        String ownerId,
        List<MemberResponseDTO> members,
        List<CardListResponseDTO> lists,
        List<TagResponseDTO> tags
) {
}
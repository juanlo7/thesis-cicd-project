package es.umu.fium.pds.flowboard.adapters.rest.dto.response.board;

import java.util.List;

public record CardListResponseDTO(
        String id,
        String title,
        Long maxSize,
        boolean undroppable,
        List<CardResponseDTO> cards
) {
}
package es.umu.fium.pds.flowboard.adapters.rest.dto.response.board;

public record TaggedCardResponseDTO(
        String listId,
        String listTitle,
        CardResponseDTO card
) {
}

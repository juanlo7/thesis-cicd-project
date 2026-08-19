package es.umu.fium.pds.flowboard.adapters.rest.mappers.board;

import es.umu.fium.pds.flowboard.adapters.rest.dto.response.board.TaggedCardResponseDTO;
import es.umu.fium.pds.flowboard.domain.ports.input.board.TaggedCardResult;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class TaggedCardRestMapper {

    private final CardRestMapper cardRestMapper;

    public TaggedCardRestMapper(CardRestMapper cardRestMapper) {
        this.cardRestMapper = cardRestMapper;
    }

    public TaggedCardResponseDTO toResponse(TaggedCardResult result) {
        return new TaggedCardResponseDTO(
                result.listId(),
                result.listTitle(),
                cardRestMapper.toResponse(result.card())
        );
    }

    public List<TaggedCardResponseDTO> toResponseList(List<TaggedCardResult> results) {
        return results.stream().map(this::toResponse).toList();
    }
}

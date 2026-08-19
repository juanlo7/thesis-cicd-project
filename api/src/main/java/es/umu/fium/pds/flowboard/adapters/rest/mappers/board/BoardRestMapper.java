package es.umu.fium.pds.flowboard.adapters.rest.mappers.board;

import es.umu.fium.pds.flowboard.adapters.rest.dto.response.board.*;
import es.umu.fium.pds.flowboard.domain.model.board.Board;
import es.umu.fium.pds.flowboard.domain.model.board.cardlist.CardList;
import es.umu.fium.pds.flowboard.domain.model.user.User;
import es.umu.fium.pds.flowboard.domain.ports.output.persistence.UserRepository;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class BoardRestMapper {
    private final CardRestMapper cardRestMapper;
    private final UserRepository userRepository;

    public BoardRestMapper(CardRestMapper cardRestMapper, UserRepository userRepository) {
        this.cardRestMapper = cardRestMapper;
        this.userRepository = userRepository;
    }

    public BoardResponseDTO toResponse(Board board) {
        List<MemberResponseDTO> members = board.getMembers().stream()
                .map(m -> {
                    //Se extrae el nombre del usuario para construir la respuesta
                    String name = userRepository.findById(m.userId())
                            .map(User::getName)
                            .orElse("Unknown");
                    String email = userRepository.findById(m.userId())
                            .map(u -> u.getEmail().getValue())
                            .orElse("Unknown");
                    return new MemberResponseDTO(m.userId().value(), name, email, m.role().name());
                })
                .toList();
        List<CardListResponseDTO> lists = board.getLists().stream()
                .map(this::toCardListResponse)
                .toList();
        List<TagResponseDTO> tags = toTagResponseList(board);
        return new BoardResponseDTO(
                board.getId().value(),
                board.getName(),
                board.getState().name(),
                board.getOwnerId().value(),
                members,
                lists,
                tags
        );
    }

    public List<TagResponseDTO> toTagResponseList(Board board) {
        return board.getTags().stream()
                .map(t -> new TagResponseDTO(t.id().value(), t.name(), t.colorHex().value()))
                .toList();
    }

    private CardListResponseDTO toCardListResponse(CardList list) {
        return new CardListResponseDTO(
                list.getId().value(),
                list.getTitle(),
                list.getMaxSize(),
                list.isUndroppable(),
                list.getCards().stream().map(cardRestMapper::toResponse).toList()
        );
    }
}

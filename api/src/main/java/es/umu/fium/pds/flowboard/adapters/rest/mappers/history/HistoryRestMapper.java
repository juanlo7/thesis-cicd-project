package es.umu.fium.pds.flowboard.adapters.rest.mappers.history;

import es.umu.fium.pds.flowboard.adapters.jpa.entity.user.UserEntity;
import es.umu.fium.pds.flowboard.adapters.jpa.repository.UserJpaRepository;
import es.umu.fium.pds.flowboard.adapters.rest.dto.response.history.HistoryEntryResponseDTO;
import es.umu.fium.pds.flowboard.adapters.rest.dto.response.history.HistoryPageResponseDTO;
import es.umu.fium.pds.flowboard.domain.model.history.GlobalHistoryEntry;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class HistoryRestMapper {
    private final UserJpaRepository userJpaRepository;

    public HistoryRestMapper(UserJpaRepository userJpaRepository) {
        this.userJpaRepository = userJpaRepository;
    }

    public List<HistoryEntryResponseDTO> toResponseList(List<GlobalHistoryEntry> entries) {
        Map<String, UserEntity> cache = new HashMap<>();
        return entries.stream().map(entry -> toResponse(entry, cache)).toList();
    }

    public HistoryPageResponseDTO toPageResponse(Page<GlobalHistoryEntry> page) {
        List<HistoryEntryResponseDTO> items = toResponseList(page.getContent());
        return new HistoryPageResponseDTO(
                items,
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.getSort().toString()
        );
    }

    private HistoryEntryResponseDTO toResponse(GlobalHistoryEntry entry, Map<String, UserEntity> cache) {
        String executedById = entry.getExecutedBy() == null ? null : entry.getExecutedBy().value();
        UserEntity user = null;
        if (executedById != null && !executedById.isBlank()) {
            user = cache.computeIfAbsent(executedById, id -> userJpaRepository.findById(id).orElse(null));
        }
        return new HistoryEntryResponseDTO(
                entry.getEntryId(),
                entry.getEventType(),
                entry.getBoardId() == null ? null : entry.getBoardId().value(),
                executedById,
                user == null ? null : user.getEmail(),
                user == null ? null : user.getName(),
                entry.getDescription(),
                entry.getOccurredAt() == null ? null : entry.getOccurredAt().toString()
        );
    }
}

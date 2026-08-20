package es.umu.fium.pds.flowboard.adapters.jpa.mappers.board;

import es.umu.fium.pds.flowboard.adapters.jpa.entity.board.BoardEntity;
import es.umu.fium.pds.flowboard.adapters.jpa.entity.board.UserBoardEntity;
import es.umu.fium.pds.flowboard.adapters.jpa.entity.board.cardlist.CardListEntity;
import es.umu.fium.pds.flowboard.adapters.jpa.entity.board.tag.TagEntity;
import es.umu.fium.pds.flowboard.domain.model.board.Board;
import es.umu.fium.pds.flowboard.domain.model.board.BoardMember;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class BoardEntitySynchronizer {
    private final MemberEntityMapper memberEntityMapper;
    private final CardListEntityMapper cardListEntityMapper;
    private final TagEntityMapper tagEntityMapper;

    public BoardEntitySynchronizer(
            MemberEntityMapper memberEntityMapper,
            CardListEntityMapper cardListEntityMapper,
            TagEntityMapper tagEntityMapper
    ) {
        this.memberEntityMapper = memberEntityMapper;
        this.cardListEntityMapper = cardListEntityMapper;
        this.tagEntityMapper = tagEntityMapper;
    }

    public void synchronize(Board source, BoardEntity target) {
        target.setName(source.getName());
        target.setState(source.getState());
        target.setOwnerId(source.getOwnerId().value());
        syncMembers(source, target);
        syncLists(source, target);
        syncTags(source, target);
    }

    private void syncMembers(Board source, BoardEntity target) {
        if (target.getMembers() == null) {
            target.setMembers(new ArrayList<>());
        }
        Map<String, UserBoardEntity> existingByUserId = target.getMembers().stream()
                .collect(Collectors.toMap(
                        ub -> ub.getUser().getUserId(),
                        Function.identity(),
                        (a, b) -> a,
                        HashMap::new
                ));
        Set<String> incomingUserIds = source.getMembers().stream()
                .map(m -> m.userId().value())
                .collect(Collectors.toSet());
        target.getMembers().removeIf(ub -> {
            boolean shouldRemove = !incomingUserIds.contains(ub.getUser().getUserId());
            if (shouldRemove && ub.getUser() != null && ub.getUser().getBoards() != null) {
                ub.getUser().getBoards().remove(ub);
            }
            return shouldRemove;
        });
        for (BoardMember member : source.getMembers()) {
            String userId = member.userId().value();
            UserBoardEntity existing = existingByUserId.get(userId);
            if (existing != null) {
                existing.setRole(member.role());
            } else {
                target.getMembers().add(memberEntityMapper.toEntity(member, target));
            }
        }
    }

    private void syncLists(Board source, BoardEntity target) {
        if (target.getLists() == null) {
            target.setLists(new ArrayList<>());
        }
        target.getLists().clear();
        List<CardListEntity> mapped = source.getLists().stream()
                .map(list -> cardListEntityMapper.toEntity(list, target))
                .toList();
        target.getLists().addAll(mapped);
    }

    private void syncTags(Board source, BoardEntity target) {
        if (target.getTags() == null) {
            target.setTags(new ArrayList<>());
        }
        target.getTags().clear();
        List<TagEntity> mapped = source.getTags().stream()
                .map(tag -> tagEntityMapper.toEntity(tag, target))
                .toList();
        target.getTags().addAll(mapped);
    }

    public void prepareForDeletion(BoardEntity target) {
        if (target.getMembers() != null) {
            for (UserBoardEntity ub : target.getMembers()) {
                if (ub.getUser() != null && ub.getUser().getBoards() != null) {
                    ub.getUser().getBoards().remove(ub);
                }
            }
        }
    }
}
package es.umu.fium.pds.flowboard.adapters.jpa.mappers.board;

import es.umu.fium.pds.flowboard.adapters.jpa.entity.board.BoardEntity;
import es.umu.fium.pds.flowboard.adapters.jpa.entity.board.UserBoardEntity;
import es.umu.fium.pds.flowboard.adapters.jpa.entity.board.cardlist.CardListEntity;
import es.umu.fium.pds.flowboard.adapters.jpa.entity.board.tag.TagEntity;
import es.umu.fium.pds.flowboard.domain.model.board.Board;
import es.umu.fium.pds.flowboard.domain.model.board.BoardId;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class BoardEntityMapper {

    private final CardListEntityMapper cardListEntityMapper;
    private final TagEntityMapper tagEntityMapper;
    private final MemberEntityMapper memberEntityMapper;

    public BoardEntityMapper(CardListEntityMapper cardListEntityMapper, TagEntityMapper tagEntityMapper, MemberEntityMapper memberEntityMapper) {
        this.cardListEntityMapper = cardListEntityMapper;
        this.tagEntityMapper = tagEntityMapper;
        this.memberEntityMapper = memberEntityMapper;
    }

    //toDomain
    public Board toDomain(BoardEntity boardEntity){
        BoardId id = BoardId.of(boardEntity.getId());
        return Board.reconstitute(
                id,
                boardEntity.getName(),
                boardEntity.getState(),
                UserId.of(boardEntity.getOwnerId()),
                boardEntity.getMembers().stream().map(memberEntityMapper::toDomain).toList(),
                boardEntity.getLists().stream().map(cardListEntityMapper::toDomain).toList(),
                boardEntity.getTags().stream().map(tagEntityMapper::toDomain).toList()
        );
    }

    //toEntity
    public BoardEntity toEntity(Board board) {
        BoardEntity boardEntity = new BoardEntity(
                board.getId().value(),
                board.getName(),
                board.getState(),
                board.getOwnerId().value(),
                new ArrayList<>(),
                new ArrayList<>(),
                new ArrayList<>()
        );

        List<UserBoardEntity> members = board.getMembers().stream()
                .map(m -> memberEntityMapper.toEntity(m, boardEntity))
                .toList();

        List<CardListEntity> lists = board.getLists().stream()
                .map(cl -> cardListEntityMapper.toEntity(cl, boardEntity))
                .toList();

        List<TagEntity> tags = board.getTags().stream()
                .map(tag -> tagEntityMapper.toEntity(tag, boardEntity))
                .toList();

        boardEntity.setMembers(members);
        boardEntity.setLists(lists);
        boardEntity.setTags(tags);


        return boardEntity;
    }
}

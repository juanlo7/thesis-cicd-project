package es.umu.fium.pds.flowboard.adapters.jpa.mappers.user;

import es.umu.fium.pds.flowboard.adapters.jpa.entity.board.UserBoardEntity;
import es.umu.fium.pds.flowboard.adapters.jpa.entity.user.UserEntity;
import es.umu.fium.pds.flowboard.adapters.jpa.mappers.board.BoardEntityMapper;
import es.umu.fium.pds.flowboard.domain.model.board.Board;
import es.umu.fium.pds.flowboard.domain.model.user.User;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class UserEntityMapper {

    private final BoardEntityMapper boardEntityMapper;

    public UserEntityMapper(BoardEntityMapper boardEntityMapper) {
        this.boardEntityMapper = boardEntityMapper;
    }


    public UserEntity toEntity(User user){
        UserEntity userEntity = new UserEntity(
                user.getId().value(),
                user.getName(),
                user.getEmail().getValue(),
                null,
                user.getPasswordHash(),
                user.isValidated()
        );

        //Mapear el mapa
        List<UserBoardEntity> userBoardsRelation = new ArrayList<>();

        for(Board board : user.getBoardSet()){
            UserBoardEntity ub = new UserBoardEntity(userEntity, boardEntityMapper.toEntity(board), user.getBoards().get(board));
            userBoardsRelation.add(ub);
        }
        userEntity.setBoards(userBoardsRelation);

        return userEntity;
    }

    public User toDomain(UserEntity userEntity) {
        User user = User.reconstitute(
                userEntity.getUserId(),
                userEntity.getName(),
                userEntity.getEmail(),
                userEntity.getPasswordHash(),
                userEntity.isValidated()
        );

        for (UserBoardEntity ub : userEntity.getBoards()) {
            Board board = boardEntityMapper.toDomain(ub.getBoard());
            user.addBoard(board, ub.getRole());
        }

        return user;
    }

}

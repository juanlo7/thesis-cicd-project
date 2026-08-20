package es.umu.fium.pds.flowboard.adapters.jpa.mappers.board;

import es.umu.fium.pds.flowboard.adapters.jpa.entity.board.BoardEntity;
import es.umu.fium.pds.flowboard.adapters.jpa.entity.board.UserBoardEntity;
import es.umu.fium.pds.flowboard.adapters.jpa.entity.user.UserEntity;
import es.umu.fium.pds.flowboard.adapters.jpa.repository.UserJpaRepository;
import es.umu.fium.pds.flowboard.domain.model.board.BoardMember;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Component;

@Component
public class MemberEntityMapper {
    private final UserJpaRepository userJpaRepository;
    @PersistenceContext
    private EntityManager entityManager;

    public MemberEntityMapper(UserJpaRepository userJpaRepository) {
        this.userJpaRepository = userJpaRepository;
    }

    public BoardMember toDomain(UserBoardEntity userBoard) {
        return new BoardMember(
                UserId.of(userBoard.getUser().getUserId()),
                userBoard.getRole()
        );
    }

    public UserBoardEntity toEntity(BoardMember member, BoardEntity boardEntity) {
        String userId = member.userId().value();
        if (!userJpaRepository.existsById(userId)) {
            throw new RuntimeException("Usuario no encontrado al mapear miembro de tablero: " + userId);
        }
        UserEntity userRef = entityManager.getReference(UserEntity.class, userId);
        return new UserBoardEntity(userRef, boardEntity, member.role());
    }
}
package es.umu.fium.pds.flowboard.adapters.jpa.repository;

import es.umu.fium.pds.flowboard.adapters.jpa.entity.board.BoardEntity;
import es.umu.fium.pds.flowboard.adapters.jpa.entity.board.card.CardEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface BoardJpaRepository extends JpaRepository<BoardEntity, String> {

    @Query("SELECT DISTINCT b FROM BoardEntity b " +
            "JOIN b.members ub " +
            "WHERE ub.user.userId = :userId")
    List<BoardEntity> findByMemberUserId(@Param("userId") String userId);

    @Query("""
            SELECT new es.umu.fium.pds.flowboard.adapters.jpa.repository.TaggedCardProjection(cl.id, cl.title, c)
            FROM BoardEntity b
            JOIN b.lists cl
            JOIN cl.cards c
            JOIN c.tagIds tagId
            WHERE b.id = :boardId
              AND tagId = :tagId
            """)
    List<TaggedCardProjection> findTaggedCardsProjection(
            @Param("boardId") String boardId,
            @Param("tagId") String tagId
    );

    @Query("""
            SELECT CASE WHEN COUNT(t) > 0 THEN true ELSE false END
            FROM BoardEntity b
            JOIN b.tags t
            WHERE b.id = :boardId
              AND t.id = :tagId
            """)
    boolean existsTagInBoard(
            @Param("boardId") String boardId,
            @Param("tagId") String tagId
    );
}

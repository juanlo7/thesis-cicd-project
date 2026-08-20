package es.umu.fium.pds.flowboard.adapters.jpa.entity.board;


import es.umu.fium.pds.flowboard.adapters.jpa.entity.user.UserEntity;
import es.umu.fium.pds.flowboard.domain.model.board.BoardState;
import es.umu.fium.pds.flowboard.domain.model.user.BoardRole;
import jakarta.persistence.*;

//Tabla de relación entre usuarios y tableros
@Entity
@Table(name = "user_board")
public class UserBoardEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "user_id", nullable = false)
    private UserEntity user;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "board_id", nullable = false)
    private BoardEntity board;


    @Enumerated(EnumType.STRING)
    private BoardRole role;

    public UserBoardEntity() {
    }

    public UserBoardEntity(UserEntity user, BoardEntity board, BoardRole role) {
        this.user = user;
        this.board = board;
        this.role = role;
    }


    public String getId() {
        return this.id;
    }

    public UserEntity getUser() {
        return this.user;
    }

    public BoardEntity getBoard() {
        return this.board;
    }

    public BoardRole getRole() {
        return this.role;
    }

    public void setRole(BoardRole role) {
        this.role = role;
    }

    public void setUser(UserEntity user) {
        this.user = user;
    }

    public void setBoard(BoardEntity board) {
        this.board = board;
    }

}

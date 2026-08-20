package es.umu.fium.pds.flowboard.adapters.jpa.entity.user;


import es.umu.fium.pds.flowboard.adapters.jpa.entity.board.UserBoardEntity;
import jakarta.persistence.*;

import java.util.List;

@Entity
@Table(name = "users")
public class UserEntity {

    @Id
    private String userId;

    private String name;

    private String email;

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    private List<UserBoardEntity> boards;

    private String passwordHash;

    private boolean validated;


    public UserEntity(String userId, String name, String email, List<UserBoardEntity> boards, String passwordHash, boolean validated){
        this.userId = userId;
        this.name = name;
        this.email = email;
        this.boards = boards;
        this.passwordHash = passwordHash;
        this.validated = validated;
    }

    public UserEntity() {

    }


    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public List<UserBoardEntity> getBoards() {
        return boards;
    }

    public void setBoards(List<UserBoardEntity> boards) {
        this.boards = boards;
    }

    public String getPasswordHash(){
        return this.passwordHash;
    }

    public void setPasswordHash(String passwordHash){
        this.passwordHash = passwordHash;
    }

    public boolean isValidated(){ return this.validated; }

    public void setValidated(boolean validated) { this.validated = validated; }
}

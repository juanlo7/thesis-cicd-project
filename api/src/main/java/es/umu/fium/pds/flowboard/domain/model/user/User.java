package es.umu.fium.pds.flowboard.domain.model.user;

import es.umu.fium.pds.flowboard.domain.model.board.Board;

import java.util.*;

public class User {
    private final UserId id;
    private final String name;
    private final Email email;
    private final Map<Board, BoardRole> boards;
    private String passwordHash;
    boolean validated; //Ha sido verificado el email del usuario?

    public User(String id, String name, String email, String passwordHash, boolean validated) {
        this.id = new UserId(id);
        this.name = name;
        this.email = new Email(email);
        this.boards = new HashMap<Board, BoardRole>();
        this.passwordHash = passwordHash;
        this.validated = validated;
    }

    public User(String name, String email, String passwordHash, boolean validated) {
        this.id = UserId.generate();
        this.name = name;
        this.email = new Email(email);
        this.boards = new HashMap<Board, BoardRole>();
        this.passwordHash = passwordHash;
        this.validated = validated;
    }

    private User(UserId id, String name, String email, String passwordHash, boolean validated) {
        this.id           = id;
        this.name         = name;
        this.email        = new Email(email);
        this.boards       = new HashMap<>();
        this.passwordHash = passwordHash;
        this.validated = validated;
    }

    public static User reconstitute(String userId, String name,
                                    String email, String passwordHash, boolean validated) {
        return new User(UserId.of(userId), name, email, passwordHash, validated);
    }

    public UserId getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public Email getEmail() {
        return email;
    }

    public Set<Board> getBoardSet() {
        return boards.keySet();
    }

    public Map<Board, BoardRole> getBoards() {
        return Collections.unmodifiableMap(this.boards);
    }

    public String getPasswordHash() {
        return this.passwordHash;
    }

    public void setPasswordHash(String newPasswordHash) {
        this.passwordHash = newPasswordHash;
    }

    public void addBoard(Board board, BoardRole role) {
        this.boards.put(board, role);
    }

    public boolean isValidated(){
        return this.validated;
    }

    public void valdiateUser(){
        this.validated = true;
    }
}

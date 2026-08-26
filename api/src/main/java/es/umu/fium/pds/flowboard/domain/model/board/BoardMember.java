package es.umu.fium.pds.flowboard.domain.model.board;

import es.umu.fium.pds.flowboard.domain.model.user.BoardRole;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;
import java.util.Objects;


//Representa pertenencia de un usuario a un tablero
public record BoardMember(UserId userId, BoardRole role) {

    public BoardMember {
        Objects.requireNonNull(userId, "UserId no puede ser null");
        Objects.requireNonNull(role,   "BoardRole no puede ser null");
    }

    //Métodos factoría
    public static BoardMember owner(UserId userId) {
        return new BoardMember(userId, BoardRole.OWNER);
    }

    public static BoardMember writer(UserId userId) {
        return new BoardMember(userId, BoardRole.WRITER);
    }

    public static BoardMember reader(UserId userId) {
        return new BoardMember(userId, BoardRole.READER);
    }

    //Permisos
    public boolean canRead()        { return role.canRead(); }
    public boolean canWrite()       { return role.canWrite(); }
    public boolean canManageBoard() { return role.canManageBoard(); }
    public boolean isOwner()        { return role == BoardRole.OWNER; }

    //Es un record: cambiar el rol devuelve una instancia nueva
    public BoardMember withRole(BoardRole newRole) {
        Objects.requireNonNull(newRole, "El nuevo rol no puede ser null");
        return new BoardMember(this.userId, newRole);
    }

}
package es.umu.fium.pds.flowboard.domain.model.user;

//Roles de un tablero
public enum BoardRole {
    //Creador del tablero con permisos totales de tablero
    //y gestión de miembros
    OWNER,

    //Puede operar sobre el contenido del tablero, pero no puede
    //eliminarlo ni gestionar miembros
    WRITER,

    //Lector que solo puede visualizar el contenido del tablero
    READER;

    public boolean canWrite() {
        return this == OWNER || this == WRITER;
    }

    public boolean canManageBoard() {
        return this == OWNER;
    }

    public boolean canRead() {
        return true;
    }
}
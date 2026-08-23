package es.umu.fium.pds.flowboard;

import es.umu.fium.pds.flowboard.domain.model.board.Board;
import es.umu.fium.pds.flowboard.domain.model.user.BoardRole;
import es.umu.fium.pds.flowboard.domain.model.user.Email;
import es.umu.fium.pds.flowboard.domain.model.user.User;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;
import es.umu.fium.pds.flowboard.domain.ports.input.board.BoardService;
import es.umu.fium.pds.flowboard.domain.ports.input.board.commands.AddMemberCommand;
import es.umu.fium.pds.flowboard.domain.ports.input.board.commands.CreateBoardCommand;
import es.umu.fium.pds.flowboard.domain.ports.input.board.commands.RemoveMemberCommand;
import es.umu.fium.pds.flowboard.domain.ports.output.persistence.BoardRepository;
import es.umu.fium.pds.flowboard.domain.ports.output.persistence.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Alta y baja de miembros contra la base de datos real.
 *
 * <p>La version anterior <strong>puenteaba el caso de uso</strong>: llamaba a {@code
 * board.addMember} y guardaba con el repositorio "para evitar el envio de correo", con lo que
 * probaba el repositorio y no el flujo. Con el buzon en proceso ese rodeo ya no hace falta: ahora
 * pasa por {@link BoardService}, que es lo que de verdad se quiere verificar: que la pertenencia
 * sobrevive al viaje de ida y vuelta por JPA.
 */
class RemoveMemberIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private BoardService boardService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BoardRepository boardRepository;

    private UserId propietario;
    private UserId colaborador;
    private Email correoPropietario;
    private Email correoColaborador;
    private Board tablero;

    @BeforeEach
    void setUp() {
        propietario = UserId.generate();
        colaborador = UserId.generate();
        correoPropietario = altaDeUsuario(propietario, "Propietaria");
        correoColaborador = altaDeUsuario(colaborador, "Colaborador");

        tablero = boardService.createBoard(new CreateBoardCommand(
                "Tablero de integración", propietario, correoPropietario,
                "Completadas", "Por hacer", 20L, 50L));
    }

    @Test
    @DisplayName("Anadir un miembro por el caso de uso lo deja persistido")
    void anadir_un_miembro_deberia_persistirlo() {
        boardService.addMember(new AddMemberCommand(
                tablero.getId(), colaborador, BoardRole.WRITER, correoColaborador, propietario));

        Board recargado = boardRepository.findById(tablero.getId()).orElseThrow();
        assertAll(
                () -> assertEquals(2, recargado.getMembers().size()),
                () -> assertTrue(recargado.isMember(colaborador)),
                () -> assertTrue(recargado.canWrite(colaborador)));
    }

    @Test
    @DisplayName("Eliminar un miembro por el caso de uso lo quita de la base de datos")
    void eliminar_un_miembro_deberia_quitarlo() {
        boardService.addMember(new AddMemberCommand(
                tablero.getId(), colaborador, BoardRole.WRITER, correoColaborador, propietario));

        boardService.removeMember(new RemoveMemberCommand(
                tablero.getId(), colaborador, correoColaborador, propietario));

        Board recargado = boardRepository.findById(tablero.getId()).orElseThrow();
        assertAll(
                () -> assertEquals(1, recargado.getMembers().size()),
                () -> assertFalse(recargado.isMember(colaborador)));
    }

    /**
     * El invariante que protege al propietario, comprobado <strong>despues</strong> de pasar por la
     * persistencia: una cosa es que el agregado en memoria lo impida y otra que siga impidiendolo
     * el agregado reconstruido desde la base de datos.
     */
    @Test
    @DisplayName("El propietario no puede ser eliminado ni siquiera por si mismo")
    void el_propietario_no_puede_ser_eliminado() {
        RemoveMemberCommand orden = new RemoveMemberCommand(
                tablero.getId(), propietario, correoPropietario, propietario);

        assertThrows(IllegalStateException.class, () -> boardService.removeMember(orden));

        Board recargado = boardRepository.findById(tablero.getId()).orElseThrow();
        assertTrue(recargado.isMember(propietario));
    }

    /** Correos unicos por ejecucion: `users.email` tiene restriccion de unicidad. */
    private Email altaDeUsuario(UserId id, String nombre) {
        String correo = nombre.toLowerCase() + "-" + id.value() + "@flowboard.test";
        userRepository.save(User.reconstitute(id.value(), nombre, correo, "hash", true));
        return new Email(correo);
    }
}

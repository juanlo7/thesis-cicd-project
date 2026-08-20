package es.umu.fium.pds.flowboard.acceptance;

import es.umu.fium.pds.flowboard.domain.exceptions.BoardLockedException;
import es.umu.fium.pds.flowboard.domain.model.board.Board;
import es.umu.fium.pds.flowboard.domain.model.board.BoardMember;
import es.umu.fium.pds.flowboard.domain.model.board.BoardState;
import es.umu.fium.pds.flowboard.domain.model.board.card.Card;
import es.umu.fium.pds.flowboard.domain.model.board.card.CardId;
import es.umu.fium.pds.flowboard.domain.model.board.card.CardTask;
import es.umu.fium.pds.flowboard.domain.model.board.cardlist.CardList;
import es.umu.fium.pds.flowboard.domain.model.user.Email;
import es.umu.fium.pds.flowboard.domain.model.user.User;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;
import es.umu.fium.pds.flowboard.domain.ports.input.board.BoardService;
import es.umu.fium.pds.flowboard.domain.ports.input.board.commands.AddCardCommand;
import es.umu.fium.pds.flowboard.domain.ports.input.board.commands.AddListCommand;
import es.umu.fium.pds.flowboard.domain.ports.input.board.commands.CreateBoardCommand;
import es.umu.fium.pds.flowboard.domain.ports.input.board.commands.LockBoardCommand;
import es.umu.fium.pds.flowboard.domain.ports.input.board.commands.MoveCardCommand;
import es.umu.fium.pds.flowboard.domain.ports.output.persistence.UserRepository;
import io.cucumber.java.es.Cuando;
import io.cucumber.java.es.Dado;
import io.cucumber.java.es.Entonces;
import io.cucumber.java.es.Y;
import org.springframework.beans.factory.annotation.Autowired;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pasos de los escenarios de gestion de tableros.
 *
 * <p>Los escenarios entran por {@link BoardService}, que es el puerto de entrada de la aplicacion.
 * En una arquitectura hexagonal ese puerto <em>es</em> el punto de acceso real: el adaptador REST
 * es solo una de las formas de llegar a el, y una bateria de pruebas es otra igual de legitima.
 *
 * <p>Cucumber crea una instancia nueva de esta clase por escenario, asi que los campos sirven de
 * estado compartido entre pasos sin arrastrar nada de un escenario al siguiente.
 */
public class GestionDeTablerosSteps {

    @Autowired
    private BoardService boardService;

    @Autowired
    private UserRepository userRepository;

    private UserId usuarioId;
    private Email usuarioEmail;
    private Board tablero;
    private CardId tareaId;
    private RuntimeException errorCapturado;

    // --- Antecedentes -------------------------------------------------------------------

    @Dado("un usuario registrado llamado {string}")
    public void unUsuarioRegistrado(String nombre) {
        usuarioId = UserId.generate();
        // El identificador va en el correo porque `users.email` es unico y los escenarios
        // comparten la misma base de datos.
        usuarioEmail = new Email(nombre.toLowerCase() + "-" + usuarioId.value() + "@flowboard.test");
        userRepository.save(User.reconstitute(
                usuarioId.value(), nombre, usuarioEmail.getValue(), "hash", true));
    }

    // --- Creacion de tableros -----------------------------------------------------------

    @Cuando("Ana crea el tablero {string}")
    public void creaElTablero(String nombre) {
        tablero = boardService.createBoard(new CreateBoardCommand(
                nombre, usuarioId, usuarioEmail, "Completadas", "Por hacer", 20L, 20L));
    }

    @Dado("que Ana ha creado el tablero {string}")
    public void haCreadoElTablero(String nombre) {
        creaElTablero(nombre);
    }

    @Entonces("el tablero tiene {int} listas")
    public void elTableroTieneListas(int esperadas) {
        assertEquals(esperadas, tablero.getLists().size());
    }

    @Y("Ana es propietaria del tablero")
    public void esPropietaria() {
        BoardMember miembro = tablero.getMembers().stream()
                .filter(m -> m.userId().equals(usuarioId))
                .findFirst()
                .orElseThrow(() -> new AssertionError("el creador deberia figurar como miembro"));
        assertTrue(miembro.isOwner());
    }

    @Y("el tablero está activo")
    public void elTableroEstaActivo() {
        assertEquals(BoardState.ACTIVE, tablero.getState());
    }

    // --- Listas -------------------------------------------------------------------------

    @Cuando("Ana añade la lista {string} con capacidad {long}")
    public void anadeLaLista(String nombre, Long capacidad) {
        tablero = boardService.addList(
                new AddListCommand(tablero.getId(), nombre, capacidad, usuarioId));
    }

    @Cuando("Ana intenta añadir la lista {string} con capacidad {long}")
    public void intentaAnadirLaLista(String nombre, Long capacidad) {
        try {
            anadeLaLista(nombre, capacidad);
        } catch (RuntimeException e) {
            errorCapturado = e;
        }
    }

    @Y("existe una lista llamada {string}")
    public void existeUnaListaLlamada(String titulo) {
        assertTrue(tablero.getLists().stream().anyMatch(l -> titulo.equals(l.getTitle())),
                "no se ha encontrado la lista " + titulo);
    }

    // --- Tarjetas -----------------------------------------------------------------------

    @Y("Ana ha añadido la tarea {string} a su lista de trabajo")
    public void haAnadidoLaTarea(String nombre) {
        CardList listaDeTrabajo = listaDeTrabajo();
        tareaId = CardId.generate();
        tablero = boardService.addCard(new AddCardCommand(
                tablero.getId(),
                new CardTask(tareaId, tablero.getId(), nombre, "descripcion"),
                listaDeTrabajo.getId(),
                usuarioId));
    }

    @Cuando("Ana mueve la tarea a la lista de completadas")
    public void mueveLaTareaACompletadas() {
        tablero = boardService.moveCard(new MoveCardCommand(
                tablero.getId(), tareaId, listaDeTrabajo().getId(), listaDeCompletadas().getId(),
                usuarioId));
    }

    @Entonces("la tarea aparece como completada")
    public void laTareaApareceComoCompletada() {
        Card tarea = tablero.getLists().stream()
                .flatMap(l -> l.getCards().stream())
                .filter(c -> c.getId().equals(tareaId))
                .findFirst()
                .orElseThrow(() -> new AssertionError("la tarea deberia seguir en el tablero"));
        assertTrue(tarea.isCompleted(), "mover a la lista de completadas debe completar la tarjeta");
    }

    // --- Bloqueo ------------------------------------------------------------------------

    @Y("Ana ha bloqueado el tablero")
    public void haBloqueadoElTablero() {
        tablero = boardService.lockBoard(new LockBoardCommand(tablero.getId(), usuarioId));
        assertEquals(BoardState.LOCKED, tablero.getState());
    }

    @Entonces("la operación es rechazada porque el tablero está bloqueado")
    public void laOperacionEsRechazada() {
        assertNotNull(errorCapturado, "se esperaba que la operacion fallase");
        assertTrue(errorCapturado instanceof BoardLockedException,
                "se esperaba BoardLockedException y se obtuvo " + errorCapturado.getClass().getSimpleName());
    }

    // --- Utilidades ---------------------------------------------------------------------

    private CardList listaDeTrabajo() {
        return tablero.getLists().stream()
                .filter(l -> !l.isUndroppable())
                .findFirst()
                .orElseThrow(() -> new AssertionError("el tablero deberia tener una lista de trabajo"));
    }

    private CardList listaDeCompletadas() {
        return tablero.getLists().stream()
                .filter(CardList::isUndroppable)
                .findFirst()
                .orElseThrow(() -> new AssertionError("el tablero deberia tener lista de completadas"));
    }
}

package es.umu.fium.pds.flowboard.fixtures;

import es.umu.fium.pds.flowboard.domain.model.board.Board;
import es.umu.fium.pds.flowboard.domain.model.board.BoardId;
import es.umu.fium.pds.flowboard.domain.model.board.card.CardId;
import es.umu.fium.pds.flowboard.domain.model.board.card.CardChecklist;
import es.umu.fium.pds.flowboard.domain.model.board.card.CardTask;
import es.umu.fium.pds.flowboard.domain.model.board.cardlist.CardList;
import es.umu.fium.pds.flowboard.domain.model.board.cardlist.CardListId;
import es.umu.fium.pds.flowboard.domain.model.board.tag.HexColor;
import es.umu.fium.pds.flowboard.domain.model.board.tag.Tag;
import es.umu.fium.pds.flowboard.domain.model.board.tag.TagId;
import es.umu.fium.pds.flowboard.domain.model.user.Email;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;

import java.util.UUID;

/**
 * Punto unico de construccion de tableros para las pruebas.
 *
 * Existe porque la misma factoria estaba copiada --con parametros distintos-- en las pruebas del
 * servicio y en las del adaptador REST, y la generacion de correos unicos, en tres sitios mas. Una
 * fixture duplicada es una fixture que diverge, y cuando diverge las pruebas dejan de hablar del
 * mismo objeto sin que nadie lo note.
 *
 * Todos los metodos devuelven el tablero con los eventos ya drenados, salvo los que dicen lo
 * contrario: quien prueba una operacion concreta no quiere encontrarse el BoardCreatedEvent del
 * constructor mezclado con lo suyo.
 */
public final class TableroMother {

    public static final String NOMBRE = "Tablero de prueba";
    public static final String LISTA_COMPLETADAS = "Completadas";
    public static final String LISTA_TRABAJO = "Por hacer";
    public static final long CAPACIDAD_COMPLETADAS = 20L;
    public static final long CAPACIDAD_TRABAJO = 50L;

    private TableroMother() {
    }

    /** Tablero recien creado, con su propietario y sus dos listas, sin eventos pendientes. */
    public static Board nuevo() {
        return nuevoDe(UserId.generate());
    }

    public static Board nuevoDe(UserId propietario) {
        Board tablero = conEventos(propietario);
        tablero.pullDomainEvents();
        return tablero;
    }

    /**
     * Igual que {@link #nuevo()} pero <strong>conservando</strong> los eventos del constructor.
     * Lo usan las pruebas que verifican precisamente que crear un tablero registra su evento.
     */
    public static Board conEventos(UserId propietario) {
        return new Board(
                BoardId.generate(), NOMBRE, propietario, new Email("propietario@flowboard.test"),
                LISTA_COMPLETADAS, LISTA_TRABAJO, CAPACIDAD_COMPLETADAS, CAPACIDAD_TRABAJO);
    }

    /** Tablero bloqueado, sin eventos pendientes. */
    public static Board bloqueado() {
        Board tablero = nuevo();
        tablero.lock(tablero.getOwnerId());
        tablero.pullDomainEvents();
        return tablero;
    }

    /** La lista de trabajo, es decir, la unica que admite tarjetas nuevas. */
    public static CardList listaDeTrabajo(Board tablero) {
        return tablero.getLists().stream()
                .filter(lista -> !lista.isUndroppable())
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("El tablero no tiene lista de trabajo"));
    }

    /** La lista de completadas, la indroppable que todo tablero tiene desde que nace. */
    public static CardList listaDeCompletadas(Board tablero) {
        return tablero.getLists().stream()
                .filter(CardList::isUndroppable)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("El tablero no tiene lista de completadas"));
    }

    /** Anade una tarea a la lista de trabajo y la devuelve. No drena eventos. */
    public static CardTask conTarea(Board tablero, String nombre) {
        CardTask tarea = new CardTask(CardId.generate(), tablero.getId(), nombre, "Descripcion");
        tablero.addCard(tarea, listaDeTrabajo(tablero).getId(), tablero.getOwnerId());
        return tarea;
    }

    /** Anade una lista de comprobacion a la lista de trabajo y la devuelve. No drena eventos. */
    public static CardChecklist conListaDeComprobacion(Board tablero, String nombre) {
        CardChecklist checklist = new CardChecklist(CardId.generate(), tablero.getId(), nombre, "Descripcion");
        tablero.addCard(checklist, listaDeTrabajo(tablero).getId(), tablero.getOwnerId());
        return checklist;
    }

    /** Anade una etiqueta al tablero y la devuelve. No drena eventos. */
    public static Tag conEtiqueta(Board tablero, String nombre) {
        Tag etiqueta = new Tag(TagId.generate(), nombre, HexColor.of("#FF0000"));
        tablero.addTag(etiqueta, tablero.getOwnerId());
        return etiqueta;
    }

    /** Una lista suelta, para las pruebas que anaden listas al tablero. */
    public static CardList lista(String titulo, long capacidad) {
        return new CardList(CardListId.generate(), titulo, capacidad);
    }

    /**
     * Direccion distinta en cada llamada.
     *
     * Los entornos de prueba conservan su base de datos entre ejecuciones, asi que una direccion
     * fija haria fallar la segunda ejecucion con "este email ya esta en uso" y el fallo pareceria
     * de la prueba cuando seria un residuo de la anterior. Es el mismo criterio de aislamiento por
     * identidad que siguen las pruebas de sistema.
     */
    public static String correoUnico() {
        return "prueba-" + UUID.randomUUID() + "@flowboard.test";
    }
}

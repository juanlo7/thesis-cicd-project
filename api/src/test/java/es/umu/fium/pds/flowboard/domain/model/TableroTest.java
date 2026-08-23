package es.umu.fium.pds.flowboard.domain.model;

import es.umu.fium.pds.flowboard.domain.exceptions.BoardLockedException;
import es.umu.fium.pds.flowboard.domain.exceptions.CardListNotFoundException;
import es.umu.fium.pds.flowboard.domain.exceptions.CardNotFoundException;
import es.umu.fium.pds.flowboard.domain.exceptions.TagNotFoundException;
import es.umu.fium.pds.flowboard.domain.model.board.Board;
import es.umu.fium.pds.flowboard.domain.model.board.BoardId;
import es.umu.fium.pds.flowboard.domain.model.board.BoardState;
import es.umu.fium.pds.flowboard.domain.model.board.card.CardId;
import es.umu.fium.pds.flowboard.domain.model.board.card.CardTask;
import es.umu.fium.pds.flowboard.domain.model.board.cardlist.CardList;
import es.umu.fium.pds.flowboard.domain.model.board.cardlist.CardListId;
import es.umu.fium.pds.flowboard.domain.model.board.tag.HexColor;
import es.umu.fium.pds.flowboard.domain.model.board.tag.Tag;
import es.umu.fium.pds.flowboard.domain.model.board.tag.TagId;
import es.umu.fium.pds.flowboard.domain.model.user.BoardRole;
import es.umu.fium.pds.flowboard.domain.model.user.Email;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;
import es.umu.fium.pds.flowboard.fixtures.TableroMother;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.ClassOrderer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestClassOrder;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas del agregado, sin Spring y sin dobles de prueba.
 *
 * El dominio de FlowBoard no depende de ningun framework --lo vigila una regla de arquitectura-- de
 * modo que sus reglas se pueden comprobar sobre objetos planos, en milisegundos y sin Docker. Hasta
 * ahora se comprobaban de rebote, desde el servicio de aplicacion y desde escenarios que necesitan
 * una base de datos real: dos capas de por medio para verificar una regla que vive aqui.
 *
 * Las clases anidadas siguen el ciclo de vida del tablero, y dentro de cada una se separa el camino
 * correcto de los caminos de error. El peso cae del lado del error a proposito: una prueba solo
 * demuestra algo si es capaz de fallar cuando el codigo se comporta mal.
 */
@TestClassOrder(ClassOrderer.OrderAnnotation.class)
class TableroTest {

    private Board tablero;
    private UserId propietario;
    private UserId colaborador;

    @BeforeEach
    void setUp() {
        propietario = UserId.generate();
        tablero = TableroMother.nuevoDe(propietario);
        colaborador = UserId.generate();
    }

    // ---------------------------------------------------------------------------------------

    @Nested
    @DisplayName("Al crear un tablero")
    @Order(1)
    class CuandoSeCrea {

        @Test
        void un_tablero_nuevo_nace_activo_y_con_sus_dos_listas() {
            assertAll(
                    () -> assertEquals(BoardState.ACTIVE, tablero.getState()),
                    () -> assertEquals(2, tablero.getLists().size()),
                    () -> assertEquals(1, tablero.getMembers().size()),
                    () -> assertTrue(tablero.getTags().isEmpty()));
        }

        @Test
        void la_lista_de_completadas_nace_marcada_como_indroppable() {
            CardList completadas = TableroMother.listaDeCompletadas(tablero);

            assertAll(
                    () -> assertTrue(completadas.isUndroppable()),
                    () -> assertEquals(TableroMother.LISTA_COMPLETADAS, completadas.getTitle()),
                    () -> assertFalse(TableroMother.listaDeTrabajo(tablero).isUndroppable()));
        }

        @Test
        void el_creador_queda_como_propietario_y_unico_miembro() {
            assertAll(
                    () -> assertTrue(tablero.isOwner(propietario)),
                    () -> assertTrue(tablero.isMember(propietario)),
                    () -> assertTrue(tablero.canWrite(propietario)),
                    () -> assertEquals(BoardRole.OWNER, tablero.getMembers().get(0).role()));
        }

        @Test
        void quien_no_es_miembro_no_puede_leer_ni_escribir() {
            assertAll(
                    () -> assertFalse(tablero.isMember(colaborador)),
                    () -> assertFalse(tablero.canRead(colaborador)),
                    () -> assertFalse(tablero.canWrite(colaborador)));
        }

        @Test
        void lanza_excepcion_si_el_nombre_esta_en_blanco() {
            BoardId id = BoardId.generate();
            Email correo = new Email("a@b.test");

            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> new Board(id, "   ", propietario, correo,
                            "Hechas", "Pendientes", 20L, 50L));

            assertEquals("El nombre no puede estar vacío", ex.getMessage());
        }

        @Test
        void lanza_excepcion_si_el_identificador_es_nulo() {
            Email correo = new Email("a@b.test");

            assertThrows(NullPointerException.class,
                    () -> new Board(null, TableroMother.NOMBRE, propietario, correo,
                            "Hechas", "Pendientes", 20L, 50L));
        }

        @Test
        void lanza_excepcion_si_el_propietario_es_nulo() {
            BoardId id = BoardId.generate();
            Email correo = new Email("a@b.test");

            assertThrows(NullPointerException.class,
                    () -> new Board(id, TableroMother.NOMBRE, null, correo,
                            "Hechas", "Pendientes", 20L, 50L));
        }
    }

    // ---------------------------------------------------------------------------------------

    @Nested
    @DisplayName("Al bloquear y desbloquear")
    @Order(2)
    class CuandoSeBloquea {

        @Test
        void bloquear_deberia_dejar_el_tablero_en_estado_bloqueado() {
            tablero.lock(propietario);

            assertEquals(BoardState.LOCKED, tablero.getState());
        }

        @Test
        void desbloquear_deberia_devolverlo_a_activo() {
            tablero.lock(propietario);
            tablero.unlock(propietario);

            assertEquals(BoardState.ACTIVE, tablero.getState());
        }

        @Test
        void lanza_excepcion_si_se_bloquea_un_tablero_ya_bloqueado() {
            tablero.lock(propietario);

            IllegalStateException ex = assertThrows(IllegalStateException.class,
                    () -> tablero.lock(propietario));

            assertEquals("El tablero ya está bloqueado", ex.getMessage());
        }

        @Test
        void lanza_excepcion_si_se_desbloquea_un_tablero_ya_activo() {
            IllegalStateException ex = assertThrows(IllegalStateException.class,
                    () -> tablero.unlock(propietario));

            assertEquals("El tablero ya está activo", ex.getMessage());
        }

        @Test
        void un_tablero_bloqueado_no_admite_listas_nuevas() {
            tablero.lock(propietario);

            CardList revision = TableroMother.lista("En revisión", 5L);

            assertThrows(BoardLockedException.class, () -> tablero.addList(revision, propietario));
        }

        @Test
        void un_tablero_bloqueado_no_admite_tarjetas_nuevas() {
            CardListId trabajo = TableroMother.listaDeTrabajo(tablero).getId();
            CardTask tarea = new CardTask(CardId.generate(), tablero.getId(), "Tarea", "Desc");
            tablero.lock(propietario);

            assertThrows(BoardLockedException.class,
                    () -> tablero.addCard(tarea, trabajo, propietario));
        }

        /**
         * Es el invariante mas facil de romper por descuido: la reaccion natural al bloquear un
         * tablero es impedirlo absolutamente, y el dominio dice que mover si se permite.
         */
        @Test
        void un_tablero_bloqueado_si_permite_mover_tarjetas() {
            CardTask tarea = TableroMother.conTarea(tablero, "Tarea");
            CardListId trabajo = TableroMother.listaDeTrabajo(tablero).getId();
            CardListId completadas = TableroMother.listaDeCompletadas(tablero).getId();
            tablero.lock(propietario);

            assertDoesNotThrow(() -> tablero.moveCard(tarea.getId(), trabajo, completadas, propietario));
        }
    }

    // ---------------------------------------------------------------------------------------

    @Nested
    @DisplayName("Al gestionar listas")
    @Order(3)
    class CuandoSeGestionanListas {

        @Test
        void anadir_una_lista_deberia_dejarla_en_el_tablero() {
            tablero.addList(TableroMother.lista("En revisión", 5L), propietario);

            assertEquals(3, tablero.getLists().size());
        }

        @Test
        void eliminar_una_lista_corriente_deberia_quitarla_del_tablero() {
            CardList revision = TableroMother.lista("En revisión", 5L);
            tablero.addList(revision, propietario);

            tablero.removeList(revision.getId(), propietario);

            assertEquals(2, tablero.getLists().size());
        }

        @Test
        void la_lista_de_completadas_no_se_puede_eliminar() {
            CardListId completadas = TableroMother.listaDeCompletadas(tablero).getId();

            IllegalStateException ex = assertThrows(IllegalStateException.class,
                    () -> tablero.removeList(completadas, propietario));

            assertAll(
                    () -> assertEquals("No se puede eliminar la lista de completadas", ex.getMessage()),
                    () -> assertEquals(2, tablero.getLists().size()));
        }

        @Test
        void lanza_excepcion_si_la_lista_no_existe() {
            CardListId inexistente = CardListId.generate();

            assertThrows(CardListNotFoundException.class,
                    () -> tablero.removeList(inexistente, propietario));
        }

        @Test
        void renombrar_una_lista_deberia_cambiar_su_titulo() {
            CardListId trabajo = TableroMother.listaDeTrabajo(tablero).getId();

            tablero.renameList(trabajo, "Pendiente", propietario);

            assertEquals("Pendiente", TableroMother.listaDeTrabajo(tablero).getTitle());
        }

        @Test
        void lanza_excepcion_si_el_titulo_nuevo_esta_en_blanco() {
            CardListId trabajo = TableroMother.listaDeTrabajo(tablero).getId();

            assertThrows(IllegalArgumentException.class,
                    () -> tablero.renameList(trabajo, "  ", propietario));
        }

        @Test
        void mover_una_lista_deberia_cambiar_su_posicion() {
            CardListId trabajo = TableroMother.listaDeTrabajo(tablero).getId();

            tablero.moveList(trabajo, 0, propietario);

            assertEquals(trabajo, tablero.getLists().get(0).getId());
        }

        @Test
        void lanza_excepcion_si_el_indice_de_destino_es_negativo() {
            CardListId trabajo = TableroMother.listaDeTrabajo(tablero).getId();

            assertThrows(IllegalArgumentException.class,
                    () -> tablero.moveList(trabajo, -1, propietario));
        }

        /** El indice valido llega hasta size()-1; el limite exacto es donde fallan estas cosas. */
        @Test
        void lanza_excepcion_si_el_indice_de_destino_es_el_tamano_de_la_lista() {
            CardListId trabajo = TableroMother.listaDeTrabajo(tablero).getId();
            int fueraPorUno = tablero.getLists().size();

            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> tablero.moveList(trabajo, fueraPorUno, propietario));

            assertEquals("Índice de destino fuera de rango", ex.getMessage());
        }
    }

    // ---------------------------------------------------------------------------------------

    @Nested
    @DisplayName("Al mover tarjetas")
    @Order(4)
    class CuandoSeMuevenTarjetas {

        private CardTask tarea;
        private CardListId trabajo;
        private CardListId completadas;

        @BeforeEach
        void prepararTarjeta() {
            tarea = TableroMother.conTarea(tablero, "Redactar la memoria");
            trabajo = TableroMother.listaDeTrabajo(tablero).getId();
            completadas = TableroMother.listaDeCompletadas(tablero).getId();
            tablero.pullDomainEvents();
        }

        @Test
        void mover_a_completadas_deberia_marcar_la_tarjeta_como_terminada() {
            tablero.moveCard(tarea.getId(), trabajo, completadas, propietario);

            assertTrue(tarea.isCompleted());
        }

        /**
         * El reverso del invariante anterior, y el que nadie recuerda comprobar: sacar la tarjeta
         * de completadas tiene que descompletarla.
         */
        @Test
        void sacar_de_completadas_deberia_descompletar_la_tarjeta() {
            tablero.moveCard(tarea.getId(), trabajo, completadas, propietario);

            tablero.moveCard(tarea.getId(), completadas, trabajo, propietario);

            assertFalse(tarea.isCompleted());
        }

        @Test
        void mover_entre_listas_corrientes_no_deberia_alterar_el_estado_de_la_tarjeta() {
            CardList revision = TableroMother.lista("En revisión", 5L);
            tablero.addList(revision, propietario);

            tablero.moveCard(tarea.getId(), trabajo, revision.getId(), propietario);

            assertFalse(tarea.isCompleted());
        }

        @Test
        void mover_a_la_misma_lista_no_deberia_hacer_nada() {
            tablero.moveCard(tarea.getId(), trabajo, trabajo, propietario);

            assertAll(
                    () -> assertFalse(tarea.isCompleted()),
                    () -> assertFalse(tablero.hasPendingEvents()),
                    () -> assertEquals(1, TableroMother.listaDeTrabajo(tablero).getCards().size()));
        }

        @Test
        void lanza_excepcion_si_la_lista_de_destino_esta_llena() {
            CardList minuscula = TableroMother.lista("Solo una", 1L);
            tablero.addList(minuscula, propietario);
            tablero.addCard(new CardTask(CardId.generate(), tablero.getId(), "Ocupante", ""),
                    minuscula.getId(), propietario);

            CardId tarjeta = tarea.getId();
            CardListId destino = minuscula.getId();

            IllegalStateException ex = assertThrows(IllegalStateException.class,
                    () -> tablero.moveCard(tarjeta, trabajo, destino, propietario));

            assertTrue(ex.getMessage().startsWith("La lista ha alcanzado su límite máximo de tarjetas"));
        }

        @Test
        void lanza_excepcion_si_la_tarjeta_no_existe() {
            CardId inexistente = CardId.generate();

            assertThrows(CardNotFoundException.class,
                    () -> tablero.renameCard(inexistente, "Otro nombre", propietario));
        }

        @Test
        void eliminar_una_tarjeta_deberia_quitarla_de_su_lista() {
            tablero.removeCard(tarea.getId(), trabajo, propietario);

            assertTrue(TableroMother.listaDeTrabajo(tablero).getCards().isEmpty());
        }
    }

    // ---------------------------------------------------------------------------------------

    @Nested
    @DisplayName("Al gestionar miembros")
    @Order(5)
    class CuandoSeGestionanMiembros {

        private final Email correo = new Email("colaborador@flowboard.test");

        @Test
        void anadir_un_miembro_deberia_dejarlo_como_miembro_del_tablero() {
            tablero.addMember(colaborador, BoardRole.WRITER, correo, propietario);

            assertAll(
                    () -> assertTrue(tablero.isMember(colaborador)),
                    () -> assertTrue(tablero.canRead(colaborador)),
                    () -> assertEquals(2, tablero.getMembers().size()));
        }

        @Test
        void un_lector_puede_leer_pero_no_escribir() {
            tablero.addMember(colaborador, BoardRole.READER, correo, propietario);

            assertAll(
                    () -> assertTrue(tablero.canRead(colaborador)),
                    () -> assertFalse(tablero.canWrite(colaborador)));
        }

        @Test
        void lanza_excepcion_si_se_anade_a_alguien_con_rol_de_propietario() {
            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> tablero.addMember(colaborador, BoardRole.OWNER, correo, propietario));

            assertEquals("No se puede añadir un miembro con rol OWNER", ex.getMessage());
        }

        @Test
        void lanza_excepcion_si_el_usuario_ya_es_miembro() {
            tablero.addMember(colaborador, BoardRole.WRITER, correo, propietario);

            IllegalStateException ex = assertThrows(IllegalStateException.class,
                    () -> tablero.addMember(colaborador, BoardRole.READER, correo, propietario));

            assertEquals("El usuario ya es miembro del tablero", ex.getMessage());
        }

        @Test
        void cambiar_el_rol_de_un_miembro_deberia_actualizar_sus_permisos() {
            tablero.addMember(colaborador, BoardRole.READER, correo, propietario);

            tablero.changeMemberRole(colaborador, BoardRole.WRITER, correo, propietario);

            assertTrue(tablero.canWrite(colaborador));
        }

        @Test
        void el_propietario_no_puede_ser_degradado() {
            Email correoPropietario = new Email("propietario@flowboard.test");

            IllegalStateException ex = assertThrows(IllegalStateException.class,
                    () -> tablero.changeMemberRole(propietario, BoardRole.READER,
                            correoPropietario, propietario));

            assertAll(
                    () -> assertEquals("No se puede cambiar el rol del dueño", ex.getMessage()),
                    () -> assertTrue(tablero.canWrite(propietario)));
        }

        @Test
        void nadie_puede_ser_ascendido_a_propietario() {
            tablero.addMember(colaborador, BoardRole.WRITER, correo, propietario);

            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> tablero.changeMemberRole(colaborador, BoardRole.OWNER, correo, propietario));

            assertEquals("No se puede asignar el rol OWNER", ex.getMessage());
        }

        @Test
        void el_propietario_no_puede_ser_eliminado() {
            Email correoPropietario = new Email("propietario@flowboard.test");

            IllegalStateException ex = assertThrows(IllegalStateException.class,
                    () -> tablero.removeMember(propietario, correoPropietario, propietario));

            assertAll(
                    () -> assertEquals("No se puede eliminar al dueño del tablero", ex.getMessage()),
                    () -> assertTrue(tablero.isMember(propietario)));
        }

        @Test
        void eliminar_un_miembro_deberia_dejarlo_fuera_del_tablero() {
            tablero.addMember(colaborador, BoardRole.WRITER, correo, propietario);

            tablero.removeMember(colaborador, correo, propietario);

            assertFalse(tablero.isMember(colaborador));
        }

        @Test
        void lanza_excepcion_si_se_elimina_a_quien_no_es_miembro() {
            IllegalStateException ex = assertThrows(IllegalStateException.class,
                    () -> tablero.removeMember(colaborador, correo, propietario));

            assertEquals("El usuario no es miembro del tablero", ex.getMessage());
        }
    }

    // ---------------------------------------------------------------------------------------

    @Nested
    @DisplayName("Al gestionar etiquetas")
    @Order(6)
    class CuandoSeGestionanEtiquetas {

        @Test
        void anadir_una_etiqueta_deberia_dejarla_en_el_tablero() {
            TableroMother.conEtiqueta(tablero, "Urgente");

            assertEquals(1, tablero.getTags().size());
        }

        @Test
        void lanza_excepcion_si_ya_existe_una_etiqueta_con_ese_nombre() {
            TableroMother.conEtiqueta(tablero, "Urgente");

            Tag duplicada = new Tag(TagId.generate(), "Urgente", HexColor.of("#00FF00"));

            IllegalStateException ex = assertThrows(IllegalStateException.class,
                    () -> tablero.addTag(duplicada, propietario));

            assertEquals("Ya existe un tag con el nombre 'Urgente'", ex.getMessage());
        }

        /** El dominio compara ignorando mayusculas, y eso hay que comprobarlo, no suponerlo. */
        @Test
        void el_nombre_duplicado_se_detecta_ignorando_mayusculas() {
            TableroMother.conEtiqueta(tablero, "Urgente");

            Tag enMayusculas = new Tag(TagId.generate(), "URGENTE", HexColor.of("#00FF00"));

            assertThrows(IllegalStateException.class,
                    () -> tablero.addTag(enMayusculas, propietario));
        }

        @Test
        void renombrar_una_etiqueta_deberia_conservar_su_color() {
            Tag urgente = TableroMother.conEtiqueta(tablero, "Urgente");

            tablero.renameTag(urgente.id(), "Prioritaria", propietario);

            Tag renombrada = tablero.getTags().get(0);
            assertAll(
                    () -> assertEquals("Prioritaria", renombrada.name()),
                    () -> assertEquals(urgente.colorHex(), renombrada.colorHex()));
        }

        @Test
        void lanza_excepcion_si_se_renombra_a_un_nombre_ya_usado() {
            Tag urgente = TableroMother.conEtiqueta(tablero, "Urgente");
            TableroMother.conEtiqueta(tablero, "Bloqueada");

            TagId id = urgente.id();

            assertThrows(IllegalStateException.class,
                    () -> tablero.renameTag(id, "Bloqueada", propietario));
        }

        @Test
        void renombrar_una_etiqueta_con_su_propio_nombre_no_deberia_fallar() {
            Tag urgente = TableroMother.conEtiqueta(tablero, "Urgente");

            assertDoesNotThrow(() -> tablero.renameTag(urgente.id(), "Urgente", propietario));
        }

        @Test
        void recolorear_una_etiqueta_deberia_conservar_su_nombre() {
            Tag urgente = TableroMother.conEtiqueta(tablero, "Urgente");

            tablero.recolorTag(urgente.id(), "#00FF00", propietario);

            Tag recoloreada = tablero.getTags().get(0);
            assertAll(
                    () -> assertEquals("Urgente", recoloreada.name()),
                    () -> assertEquals("#00FF00", recoloreada.colorHex().value()));
        }

        /**
         * Al borrar una etiqueta no basta con quitarla de la lista del tablero: hay que arrancarla
         * de todas las tarjetas que la llevaban, o quedarian apuntando a algo que ya no existe.
         */
        @Test
        void eliminar_una_etiqueta_deberia_quitarla_tambien_de_las_tarjetas() {
            CardTask tarea = TableroMother.conTarea(tablero, "Redactar la memoria");
            Tag urgente = TableroMother.conEtiqueta(tablero, "Urgente");
            tablero.addTagToCard(tarea.getId(), urgente.id(), propietario);

            tablero.removeTag(urgente.id(), propietario);

            assertAll(
                    () -> assertTrue(tablero.getTags().isEmpty()),
                    () -> assertFalse(tarea.getTags().contains(urgente.id())));
        }

        @Test
        void lanza_excepcion_si_la_etiqueta_no_existe() {
            TagId inexistente = TagId.generate();

            assertThrows(TagNotFoundException.class,
                    () -> tablero.removeTag(inexistente, propietario));
        }
    }
}

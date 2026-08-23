package es.umu.fium.pds.flowboard.domain.model;

import es.umu.fium.pds.flowboard.domain.model.board.Board;
import es.umu.fium.pds.flowboard.domain.model.board.BoardId;
import es.umu.fium.pds.flowboard.domain.model.board.card.CardChecklist;
import es.umu.fium.pds.flowboard.domain.model.board.card.CardId;
import es.umu.fium.pds.flowboard.domain.model.board.card.CardTask;
import es.umu.fium.pds.flowboard.domain.model.board.card.CheckItem;
import es.umu.fium.pds.flowboard.domain.model.board.card.CheckItemId;
import es.umu.fium.pds.flowboard.domain.model.board.card.SubTask;
import es.umu.fium.pds.flowboard.domain.model.board.card.SubTaskId;
import es.umu.fium.pds.flowboard.domain.model.board.tag.TagId;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;
import es.umu.fium.pds.flowboard.fixtures.TableroMother;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.ClassOrderer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestClassOrder;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas de las tarjetas y de sus dos variantes.
 *
 * FlowBoard distingue dos tipos --{@link CardTask} con subtareas y {@link CardChecklist} con items
 * de comprobacion-- y el agregado los diferencia en tiempo de ejecucion. Confundirlos es un error
 * que ninguna comprobacion estatica atrapa, asi que se prueban los dos sentidos: la operacion
 * correcta sobre el tipo correcto, y la operacion sobre el tipo equivocado.
 */
@TestClassOrder(ClassOrderer.OrderAnnotation.class)
class TarjetaTest {

    private BoardId tableroId;
    private UserId actor;

    @BeforeEach
    void setUp() {
        tableroId = BoardId.generate();
        actor = UserId.generate();
    }

    private CardTask tarea() {
        return new CardTask(CardId.generate(), tableroId, "Redactar la memoria", "Descripcion");
    }

    // ---------------------------------------------------------------------------------------

    @Nested
    @DisplayName("Al completar y descompletar")
    @Order(1)
    class CuandoSeCompleta {

        @Test
        void una_tarjeta_nueva_nace_sin_completar() {
            assertFalse(tarea().isCompleted());
        }

        @Test
        void completar_deberia_marcarla_como_terminada() {
            CardTask tarjeta = tarea();

            tarjeta.complete(actor);

            assertTrue(tarjeta.isCompleted());
        }

        @Test
        void lanza_excepcion_si_se_completa_una_tarjeta_ya_completada() {
            CardTask tarjeta = tarea();
            tarjeta.complete(actor);

            assertThrows(IllegalStateException.class, () -> tarjeta.complete(actor));
        }

        @Test
        void lanza_excepcion_si_se_descompleta_una_tarjeta_que_no_estaba_completada() {
            CardTask tarjeta = tarea();

            assertThrows(IllegalStateException.class, () -> tarjeta.uncomplete(actor));
        }

        @Test
        void descompletar_deberia_devolverla_a_pendiente() {
            CardTask tarjeta = tarea();
            tarjeta.complete(actor);

            tarjeta.uncomplete(actor);

            assertFalse(tarjeta.isCompleted());
        }
    }

    // ---------------------------------------------------------------------------------------

    @Nested
    @DisplayName("Al renombrar y describir")
    @Order(2)
    class CuandoSeEdita {

        @Test
        void renombrar_deberia_cambiar_el_nombre() {
            CardTask tarjeta = tarea();

            tarjeta.rename("Otro nombre", actor);

            assertEquals("Otro nombre", tarjeta.getName());
        }

        @ParameterizedTest
        @ValueSource(strings = {"", "   "})
        void lanza_excepcion_si_el_nombre_nuevo_esta_en_blanco(String nombre) {
            CardTask tarjeta = tarea();

            assertThrows(IllegalArgumentException.class, () -> tarjeta.rename(nombre, actor));
        }

        @Test
        void cambiar_la_descripcion_deberia_actualizarla() {
            CardTask tarjeta = tarea();

            tarjeta.changeDescription("Nueva descripcion", actor);

            assertEquals("Nueva descripcion", tarjeta.getDescription());
        }

        @Test
        void lanza_excepcion_si_la_descripcion_es_nula() {
            CardTask tarjeta = tarea();

            assertThrows(NullPointerException.class, () -> tarjeta.changeDescription(null, actor));
        }
    }

    // ---------------------------------------------------------------------------------------

    @Nested
    @DisplayName("Al etiquetar")
    @Order(3)
    class CuandoSeEtiqueta {

        @Test
        void anadir_una_etiqueta_deberia_dejarla_en_la_tarjeta() {
            CardTask tarjeta = tarea();
            TagId etiqueta = TagId.generate();

            tarjeta.addTag(etiqueta, actor);

            assertTrue(tarjeta.getTags().contains(etiqueta));
        }

        @Test
        void lanza_excepcion_si_la_etiqueta_ya_estaba_puesta() {
            CardTask tarjeta = tarea();
            TagId etiqueta = TagId.generate();
            tarjeta.addTag(etiqueta, actor);

            assertThrows(IllegalStateException.class, () -> tarjeta.addTag(etiqueta, actor));
        }

        @Test
        void quitar_una_etiqueta_deberia_sacarla_de_la_tarjeta() {
            CardTask tarjeta = tarea();
            TagId etiqueta = TagId.generate();
            tarjeta.addTag(etiqueta, actor);

            tarjeta.removeTag(etiqueta, actor);

            assertFalse(tarjeta.getTags().contains(etiqueta));
        }

        @Test
        void lanza_excepcion_si_se_quita_una_etiqueta_que_no_estaba() {
            CardTask tarjeta = tarea();

            TagId inexistente = TagId.generate();

            assertThrows(IllegalStateException.class,
                    () -> tarjeta.removeTag(inexistente, actor));
        }
    }

    // ---------------------------------------------------------------------------------------

    @Nested
    @DisplayName("Al gestionar subtareas de una tarea")
    @Order(4)
    class CuandoSeGestionanSubtareas {

        @Test
        void anadir_una_subtarea_deberia_dejarla_en_la_tarea() {
            CardTask tarjeta = tarea();

            tarjeta.addSubTask(new SubTask(SubTaskId.generate(), "Buscar fuentes", ""), actor);

            assertEquals(1, tarjeta.getSubTasks().size());
        }

        @Test
        void lanza_excepcion_si_la_subtarea_ya_existe() {
            CardTask tarjeta = tarea();
            SubTask subtarea = new SubTask(SubTaskId.generate(), "Buscar fuentes", "");
            tarjeta.addSubTask(subtarea, actor);

            assertThrows(IllegalStateException.class, () -> tarjeta.addSubTask(subtarea, actor));
        }

        @Test
        void completar_una_subtarea_deberia_marcarla() {
            CardTask tarjeta = tarea();
            SubTask subtarea = new SubTask(SubTaskId.generate(), "Buscar fuentes", "");
            tarjeta.addSubTask(subtarea, actor);

            tarjeta.completeSubTask(subtarea.getId(), actor);

            assertTrue(subtarea.isCompleted());
        }

        @Test
        void descompletar_una_subtarea_deberia_desmarcarla() {
            CardTask tarjeta = tarea();
            SubTask subtarea = new SubTask(SubTaskId.generate(), "Buscar fuentes", "");
            tarjeta.addSubTask(subtarea, actor);
            tarjeta.completeSubTask(subtarea.getId(), actor);

            tarjeta.uncompleteSubTask(subtarea.getId(), actor);

            assertFalse(subtarea.isCompleted());
        }

        @Test
        void actualizar_una_subtarea_deberia_cambiar_nombre_y_descripcion() {
            CardTask tarjeta = tarea();
            SubTask subtarea = new SubTask(SubTaskId.generate(), "Buscar fuentes", "");
            tarjeta.addSubTask(subtarea, actor);

            tarjeta.updateSubTask(subtarea.getId(), "Revisar fuentes", "Con calma", actor);

            assertAll(
                    () -> assertEquals("Revisar fuentes", subtarea.getName()),
                    () -> assertEquals("Con calma", subtarea.getDescription()));
        }

        /** Una descripcion nula se guarda como cadena vacia; es un comportamiento deliberado. */
        @Test
        void actualizar_con_descripcion_nula_deberia_dejarla_vacia() {
            CardTask tarjeta = tarea();
            SubTask subtarea = new SubTask(SubTaskId.generate(), "Buscar fuentes", "Algo");
            tarjeta.addSubTask(subtarea, actor);

            tarjeta.updateSubTask(subtarea.getId(), "Revisar fuentes", null, actor);

            assertEquals("", subtarea.getDescription());
        }

        @Test
        void eliminar_una_subtarea_deberia_sacarla_de_la_tarea() {
            CardTask tarjeta = tarea();
            SubTask subtarea = new SubTask(SubTaskId.generate(), "Buscar fuentes", "");
            tarjeta.addSubTask(subtarea, actor);

            tarjeta.removeSubTask(subtarea.getId(), actor);

            assertTrue(tarjeta.getSubTasks().isEmpty());
        }

        @Test
        void lanza_excepcion_si_la_subtarea_no_existe() {
            CardTask tarjeta = tarea();

            SubTaskId inexistente = SubTaskId.generate();

            assertThrows(IllegalStateException.class,
                    () -> tarjeta.removeSubTask(inexistente, actor));
        }
    }

    // ---------------------------------------------------------------------------------------

    @Nested
    @DisplayName("Al gestionar items de una lista de comprobacion")
    @Order(5)
    class CuandoSeGestionanItems {

        private CardChecklist checklist() {
            return new CardChecklist(CardId.generate(), tableroId, "Preparar la defensa", "Desc");
        }

        @Test
        void anadir_un_item_deberia_dejarlo_en_la_lista() {
            CardChecklist tarjeta = checklist();

            tarjeta.addCheckItem(new CheckItem(CheckItemId.generate(), "Imprimir"), actor);

            assertEquals(1, tarjeta.getCheckItems().size());
        }

        @Test
        void marcar_un_item_deberia_dejarlo_comprobado() {
            CardChecklist tarjeta = checklist();
            CheckItem item = new CheckItem(CheckItemId.generate(), "Imprimir");
            tarjeta.addCheckItem(item, actor);

            tarjeta.checkItem(item.getId(), actor);

            assertTrue(item.isChecked());
        }

        @Test
        void desmarcar_un_item_deberia_dejarlo_sin_comprobar() {
            CardChecklist tarjeta = checklist();
            CheckItem item = new CheckItem(CheckItemId.generate(), "Imprimir");
            tarjeta.addCheckItem(item, actor);
            tarjeta.checkItem(item.getId(), actor);

            tarjeta.uncheckItem(item.getId(), actor);

            assertFalse(item.isChecked());
        }

        @Test
        void eliminar_un_item_deberia_sacarlo_de_la_lista() {
            CardChecklist tarjeta = checklist();
            CheckItem item = new CheckItem(CheckItemId.generate(), "Imprimir");
            tarjeta.addCheckItem(item, actor);

            tarjeta.removeCheckItem(item.getId(), actor);

            assertTrue(tarjeta.getCheckItems().isEmpty());
        }

        @Test
        void lanza_excepcion_si_el_item_no_existe() {
            CardChecklist tarjeta = checklist();

            CheckItemId inexistente = CheckItemId.generate();

            assertThrows(IllegalStateException.class,
                    () -> tarjeta.checkItem(inexistente, actor));
        }
    }

    // ---------------------------------------------------------------------------------------

    @Nested
    @DisplayName("Al confundir los dos tipos de tarjeta")
    @Order(6)
    class CuandoSeConfundenLosTipos {

        private Board tablero;
        private UserId propietario;

        @BeforeEach
        void prepararTablero() {
            propietario = UserId.generate();
            tablero = TableroMother.nuevoDe(propietario);
        }

        @Test
        void lanza_excepcion_al_anadir_una_subtarea_a_una_lista_de_comprobacion() {
            CardChecklist checklist = TableroMother.conListaDeComprobacion(tablero, "Preparar defensa");

            CardId id = checklist.getId();
            SubTask subtarea = new SubTask(SubTaskId.generate(), "Imprimir", "");

            IllegalStateException ex = assertThrows(IllegalStateException.class,
                    () -> tablero.addSubTask(id, subtarea, propietario));

            assertEquals("La tarjeta no es de tipo CardTask", ex.getMessage());
        }

        /** El sentido contrario, que hasta ahora no comprobaba nadie. */
        @Test
        void lanza_excepcion_al_anadir_un_item_de_comprobacion_a_una_tarea() {
            CardTask tarea = TableroMother.conTarea(tablero, "Redactar la memoria");

            CardId id = tarea.getId();
            CheckItem item = new CheckItem(CheckItemId.generate(), "Imprimir");

            IllegalStateException ex = assertThrows(IllegalStateException.class,
                    () -> tablero.addCheckItem(id, item, propietario));

            assertEquals("La tarjeta no es de tipo CardChecklist", ex.getMessage());
        }
    }
}

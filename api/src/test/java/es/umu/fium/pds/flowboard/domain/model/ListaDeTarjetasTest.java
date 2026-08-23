package es.umu.fium.pds.flowboard.domain.model;

import es.umu.fium.pds.flowboard.domain.model.board.BoardId;
import es.umu.fium.pds.flowboard.domain.model.board.card.Card;
import es.umu.fium.pds.flowboard.domain.model.board.card.CardId;
import es.umu.fium.pds.flowboard.domain.model.board.card.CardTask;
import es.umu.fium.pds.flowboard.domain.model.board.cardlist.CardList;
import es.umu.fium.pds.flowboard.domain.model.board.cardlist.CardListId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.ClassOrderer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestClassOrder;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas de {@link CardList}, la entidad interna que guarda las tarjetas y su capacidad.
 *
 * No registra eventos: de eso se encarga el agregado. Lo que si le pertenece --y es lo que se
 * comprueba aqui-- son sus limites: una capacidad valida, una lista que se niega a admitir mas de
 * lo que cabe, y la lista de completadas, que nace marcada de otra manera.
 */
@TestClassOrder(ClassOrderer.OrderAnnotation.class)
class ListaDeTarjetasTest {

    private BoardId tableroId;

    @BeforeEach
    void setUp() {
        tableroId = BoardId.generate();
    }

    private CardTask tarjeta(String nombre) {
        return new CardTask(CardId.generate(), tableroId, nombre, "Descripcion");
    }

    // ---------------------------------------------------------------------------------------

    @Nested
    @DisplayName("Al construir una lista")
    @Order(1)
    class CuandoSeConstruye {

        @Test
        void una_lista_nueva_nace_vacia_y_droppable() {
            CardList lista = new CardList(CardListId.generate(), "Por hacer", 50L);

            assertAll(
                    () -> assertTrue(lista.getCards().isEmpty()),
                    () -> assertFalse(lista.isUndroppable()),
                    () -> assertEquals(50L, lista.getMaxSize()));
        }

        /**
         * Los dos valores que rodean el limite inferior. Cero es el caso que se cuela cuando la
         * comprobacion se escribe con `< 0` en lugar de `<= 0`.
         */
        @ParameterizedTest
        @ValueSource(longs = {0L, -1L})
        void lanza_excepcion_si_la_capacidad_no_es_positiva(long capacidad) {
            CardListId id = CardListId.generate();

            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> new CardList(id, "Por hacer", capacidad));

            assertEquals("El tamaño máximo debe ser mayor que 0", ex.getMessage());
        }

        @Test
        void acepta_exactamente_la_capacidad_maxima_permitida() {
            assertDoesNotThrow(() -> new CardList(CardListId.generate(), "Por hacer",
                    CardList.MAX_ALLOWED_SIZE));
        }

        @Test
        void lanza_excepcion_si_la_capacidad_supera_el_maximo_por_uno() {
            CardListId id = CardListId.generate();

            assertThrows(IllegalArgumentException.class,
                    () -> new CardList(id, "Por hacer", CardList.MAX_ALLOWED_SIZE + 1));
        }

        @ParameterizedTest
        @ValueSource(strings = {"", "   "})
        void lanza_excepcion_si_el_titulo_esta_en_blanco(String titulo) {
            CardListId id = CardListId.generate();

            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> new CardList(id, titulo, 50L));

            assertEquals("El título no puede estar vacío", ex.getMessage());
        }

        @Test
        void lanza_excepcion_si_la_capacidad_es_nula() {
            CardListId id = CardListId.generate();

            assertThrows(NullPointerException.class,
                    () -> new CardList(id, "Por hacer", null));
        }

        @Test
        void la_lista_de_completadas_nace_indroppable() {
            CardList completadas = CardList.generateUndroppeableCardList(
                    CardListId.generate(), "Completadas", 20L);

            assertTrue(completadas.isUndroppable());
        }

        @Test
        void la_lista_de_completadas_valida_su_capacidad_igual_que_cualquier_otra() {
            CardListId id = CardListId.generate();

            assertThrows(IllegalArgumentException.class,
                    () -> CardList.generateUndroppeableCardList(id, "Completadas", 0L));
        }
    }

    // ---------------------------------------------------------------------------------------

    @Nested
    @DisplayName("Al insertar y quitar tarjetas")
    @Order(2)
    class CuandoSeInsertan {

        @Test
        void insertar_deberia_dejar_la_tarjeta_en_la_lista() {
            CardList lista = new CardList(CardListId.generate(), "Por hacer", 2L);

            lista.insert(tarjeta("Una tarea"));

            assertEquals(1, lista.getCards().size());
        }

        @Test
        void una_lista_con_hueco_no_deberia_quejarse_de_capacidad() {
            CardList lista = new CardList(CardListId.generate(), "Por hacer", 2L);
            lista.insert(tarjeta("Una tarea"));

            assertDoesNotThrow(lista::assertHasCapacity);
        }

        @Test
        void lanza_excepcion_al_insertar_en_una_lista_llena() {
            CardList lista = new CardList(CardListId.generate(), "Solo una", 1L);
            lista.insert(tarjeta("Ocupante"));

            CardTask sobrante = tarjeta("Sobrante");

            IllegalStateException ex = assertThrows(IllegalStateException.class,
                    () -> lista.insert(sobrante));

            assertAll(
                    () -> assertTrue(ex.getMessage().startsWith(
                            "La lista ha alcanzado su límite máximo de tarjetas")),
                    () -> assertEquals(1, lista.getCards().size()));
        }

        @Test
        void quitar_deberia_devolver_la_tarjeta_y_sacarla_de_la_lista() {
            CardList lista = new CardList(CardListId.generate(), "Por hacer", 5L);
            CardTask tarea = tarjeta("Una tarea");
            lista.insert(tarea);

            assertAll(
                    () -> assertEquals(tarea, lista.remove(tarea.getId())),
                    () -> assertTrue(lista.getCards().isEmpty()));
        }

        @Test
        void lanza_excepcion_al_quitar_una_tarjeta_que_no_esta() {
            CardList lista = new CardList(CardListId.generate(), "Por hacer", 5L);

            CardId inexistente = CardId.generate();

            IllegalStateException ex = assertThrows(IllegalStateException.class,
                    () -> lista.remove(inexistente));

            assertEquals("La tarjeta no existe en esta lista", ex.getMessage());
        }

        /** La lista devuelta es de solo lectura: nadie debe poder saltarse la capacidad por ahi. */
        @Test
        void la_coleccion_de_tarjetas_que_devuelve_no_se_puede_modificar() {
            CardList lista = new CardList(CardListId.generate(), "Por hacer", 5L);

            List<Card> soloLectura = lista.getCards();
            CardTask colada = tarjeta("Colada por la puerta de atrás");

            assertThrows(UnsupportedOperationException.class, () -> soloLectura.add(colada));
        }
    }

    // ---------------------------------------------------------------------------------------

    @Nested
    @DisplayName("Al modificar titulo y capacidad")
    @Order(3)
    class CuandoSeModifica {

        @Test
        void cambiar_el_titulo_deberia_actualizarlo() {
            CardList lista = new CardList(CardListId.generate(), "Por hacer", 5L);

            lista.setTitle("Pendiente");

            assertEquals("Pendiente", lista.getTitle());
        }

        @Test
        void lanza_excepcion_si_el_titulo_nuevo_esta_en_blanco() {
            CardList lista = new CardList(CardListId.generate(), "Por hacer", 5L);

            assertThrows(IllegalArgumentException.class, () -> lista.setTitle("  "));
        }

        @Test
        void cambiar_la_capacidad_deberia_actualizarla() {
            CardList lista = new CardList(CardListId.generate(), "Por hacer", 5L);

            lista.setMaxSize(10L);

            assertEquals(10L, lista.getMaxSize());
        }

        @ParameterizedTest
        @ValueSource(longs = {0L, -1L})
        void lanza_excepcion_si_la_capacidad_nueva_no_es_positiva(long capacidad) {
            CardList lista = new CardList(CardListId.generate(), "Por hacer", 5L);

            assertThrows(IllegalArgumentException.class, () -> lista.setMaxSize(capacidad));
        }
    }
}

package es.umu.fium.pds.flowboard.domain.model;

import es.umu.fium.pds.flowboard.domain.exceptions.EmailNotValidException;
import es.umu.fium.pds.flowboard.domain.model.board.BoardMember;
import es.umu.fium.pds.flowboard.domain.model.board.tag.HexColor;
import es.umu.fium.pds.flowboard.domain.model.board.tag.Tag;
import es.umu.fium.pds.flowboard.domain.model.board.tag.TagId;
import es.umu.fium.pds.flowboard.domain.model.user.BoardRole;
import es.umu.fium.pds.flowboard.domain.model.user.Email;
import es.umu.fium.pds.flowboard.domain.model.user.UserId;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas de los objetos de valor del dominio.
 *
 * Un objeto de valor que acepta datos invalidos deja de ser una garantia y pasa a ser un envoltorio:
 * si {@code Email} admite cualquier cadena, el resto del dominio ya no puede dar por hecho que un
 * correo es un correo. Por eso lo que mas se prueba aqui es lo que deben rechazar.
 *
 * Los casos invalidos van parametrizados: son variaciones del mismo caso, y escribir un metodo por
 * cada una solo repetiria el cuerpo cambiando la cadena.
 */
class ObjetosDeValorTest {

    @Nested
    @DisplayName("Correo electronico")
    class CorreoElectronico {

        @ParameterizedTest
        @ValueSource(strings = {
                "ana@flowboard.test",
                "ana.perez@flowboard.test",
                "ana+etiqueta@flowboard.test",
                "ana_perez@sub.flowboard.test"})
        void acepta_las_direcciones_bien_formadas(String direccion) {
            assertEquals(direccion, new Email(direccion).getValue());
        }

        @ParameterizedTest
        @ValueSource(strings = {"", "   ", "ana", "ana@", "@flowboard.test", "ana flowboard.test",
                "ana@flow board.test"})
        void lanza_excepcion_si_la_direccion_esta_mal_formada(String direccion) {
            assertThrows(EmailNotValidException.class, () -> new Email(direccion));
        }

        @Test
        void lanza_excepcion_si_la_direccion_es_nula() {
            assertThrows(EmailNotValidException.class, () -> new Email(null));
        }
    }

    @Nested
    @DisplayName("Color hexadecimal")
    class ColorHexadecimal {

        @ParameterizedTest
        @ValueSource(strings = {"#000000", "#FFFFFF", "#a1b2c3", "#A1B2C3"})
        void acepta_los_colores_de_seis_digitos(String color) {
            assertEquals(color, HexColor.of(color).value());
        }

        /**
         * Los tres primeros son los que se cuelan cuando la expresion regular no esta anclada, y el
         * abreviado de tres digitos es el error mas comun al escribirlos a mano.
         */
        @ParameterizedTest
        @ValueSource(strings = {"FF0000", "#FF00", "#FF00000", "#GGGGGG", "rojo", "#FF0000 "})
        void lanza_excepcion_si_el_color_no_tiene_formato_valido(String color) {
            assertThrows(IllegalArgumentException.class, () -> HexColor.of(color));
        }

        @Test
        void lanza_excepcion_si_el_color_es_nulo() {
            assertThrows(NullPointerException.class, () -> HexColor.of(null));
        }
    }

    @Nested
    @DisplayName("Etiqueta")
    class Etiqueta {

        @Test
        void una_etiqueta_valida_conserva_lo_que_se_le_da() {
            TagId id = TagId.generate();

            Tag etiqueta = new Tag(id, "Urgente", HexColor.of("#FF0000"));

            assertAll(
                    () -> assertEquals(id, etiqueta.id()),
                    () -> assertEquals("Urgente", etiqueta.name()),
                    () -> assertEquals("#FF0000", etiqueta.colorHex().value()));
        }

        @ParameterizedTest
        @ValueSource(strings = {"", "   "})
        void lanza_excepcion_si_el_nombre_esta_en_blanco(String nombre) {
            TagId id = TagId.generate();
            HexColor color = HexColor.of("#FF0000");

            assertThrows(IllegalArgumentException.class, () -> new Tag(id, nombre, color));
        }

        @Test
        void lanza_excepcion_si_el_color_es_nulo() {
            TagId id = TagId.generate();

            assertThrows(NullPointerException.class, () -> new Tag(id, "Urgente", null));
        }

        @Test
        void la_factoria_valida_el_color_igual_que_el_constructor() {
            assertThrows(IllegalArgumentException.class, () -> Tag.create("Urgente", "rojo"));
        }
    }

    @Nested
    @DisplayName("Rol y pertenencia a un tablero")
    class RolYPertenencia {

        /**
         * La tabla de permisos completa. Escrita asi se lee de un vistazo, y anadir un rol nuevo
         * obliga a decidir explicitamente que puede hacer.
         */
        @ParameterizedTest
        @CsvSource({
                "OWNER,  true,  true,  true",
                "WRITER, true,  true,  false",
                "READER, true,  false, false"})
        void cada_rol_concede_exactamente_los_permisos_que_le_corresponden(
                BoardRole rol, boolean lee, boolean escribe, boolean gestiona) {
            assertAll(
                    () -> assertEquals(lee, rol.canRead()),
                    () -> assertEquals(escribe, rol.canWrite()),
                    () -> assertEquals(gestiona, rol.canManageBoard()));
        }

        @Test
        void las_factorias_de_pertenencia_asignan_su_rol() {
            UserId usuario = UserId.generate();

            assertAll(
                    () -> assertEquals(BoardRole.OWNER, BoardMember.owner(usuario).role()),
                    () -> assertEquals(BoardRole.WRITER, BoardMember.writer(usuario).role()),
                    () -> assertEquals(BoardRole.READER, BoardMember.reader(usuario).role()),
                    () -> assertTrue(BoardMember.owner(usuario).isOwner()),
                    () -> assertFalse(BoardMember.reader(usuario).isOwner()));
        }

        /**
         * Es un record: cambiar el rol tiene que devolver una instancia nueva y dejar intacta la
         * anterior. Si mutara, dos referencias al mismo miembro se pisarian.
         */
        @Test
        void cambiar_el_rol_deberia_devolver_una_instancia_nueva() {
            BoardMember lector = BoardMember.reader(UserId.generate());

            BoardMember escritor = lector.withRole(BoardRole.WRITER);

            assertAll(
                    () -> assertNotSame(lector, escritor),
                    () -> assertEquals(BoardRole.READER, lector.role()),
                    () -> assertEquals(BoardRole.WRITER, escritor.role()),
                    () -> assertEquals(lector.userId(), escritor.userId()));
        }

        @Test
        void lanza_excepcion_si_el_rol_nuevo_es_nulo() {
            BoardMember miembro = BoardMember.reader(UserId.generate());

            assertThrows(NullPointerException.class, () -> miembro.withRole(null));
        }

        @Test
        void lanza_excepcion_si_se_construye_una_pertenencia_sin_usuario() {
            assertThrows(NullPointerException.class, () -> new BoardMember(null, BoardRole.READER));
        }

        @Test
        void dos_identificadores_generados_nunca_coinciden() {
            assertAll(
                    () -> assertNotSame(UserId.generate(), UserId.generate()),
                    () -> assertDoesNotThrow(TagId::generate));
        }
    }
}

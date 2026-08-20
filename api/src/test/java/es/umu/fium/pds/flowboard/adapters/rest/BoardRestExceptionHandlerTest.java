package es.umu.fium.pds.flowboard.adapters.rest;
import es.umu.fium.pds.flowboard.domain.exceptions.BoardNotFoundException;
import es.umu.fium.pds.flowboard.domain.exceptions.EmailNotValidException;
import es.umu.fium.pds.flowboard.domain.exceptions.UserNotFoundException;
import org.springframework.mail.MailSendException;
import es.umu.fium.pds.flowboard.domain.model.board.BoardId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.http.HttpMethod;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
class BoardRestExceptionHandlerTest {
    private MockMvc mockMvc;
    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new DummyExceptionController())
                .setControllerAdvice(new BoardRestExceptionHandler())
                .build();
    }
    @Test
    void boardNotFound_mapsTo404() throws Exception {
        mockMvc.perform(get("/test/not-found"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"));
    }
    @Test
    void illegalArgument_mapsTo400() throws Exception {
        mockMvc.perform(get("/test/bad-request"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"));
    }
    @Test
    void security_mapsTo403() throws Exception {
        mockMvc.perform(get("/test/forbidden"))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.error").value("Forbidden"));
    }
    @Test
    void generic_mapsTo500() throws Exception {
        mockMvc.perform(get("/test/error"))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.error").value("Internal Server Error"));
    }
    /*
     * Los tres casos siguientes cubren la correccion del 500 de POST /members/invite. Antes,
     * un correo mal formado, un usuario inexistente y un fallo del servidor SMTP acababan los
     * tres en el manejador generico y se presentaban como error interno.
     */

    @Test
    void invalidEmailFormat_mapsTo400() throws Exception {
        mockMvc.perform(get("/test/invalid-email"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"));
    }

    @Test
    void userNotFound_mapsTo404() throws Exception {
        mockMvc.perform(get("/test/user-not-found"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"));
    }

    @Test
    void mailFailure_mapsTo502() throws Exception {
        mockMvc.perform(get("/test/mail-failure"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.status").value(502))
                .andExpect(jsonPath("$.error").value("Bad Gateway"));
    }

    /*
     * Ruta inexistente bajo un prefijo excluido del fallback de la SPA. SpaWebConfig devuelve
     * null para ellos, lo que se traduce en NoResourceFoundException; sin manejador propio caia
     * en el generico y salia 500. Lo destapo el entorno de produccion al desactivar SpringDoc:
     * /v3/api-docs dejaba de tener controlador y devolvia 500 en lugar de 404.
     */
    @Test
    void missingStaticResource_mapsTo404() throws Exception {
        mockMvc.perform(get("/test/no-resource"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"));
    }

    @RestController
    static class DummyExceptionController {
        @GetMapping("/test/not-found")
        public void notFound() {
            throw new BoardNotFoundException(BoardId.generate());
        }
        @GetMapping("/test/bad-request")
        public void badRequest() {
            throw new IllegalArgumentException("entrada inválida");
        }
        @GetMapping("/test/forbidden")
        public void forbidden() {
            throw new SecurityException("sin permisos");
        }
        @GetMapping("/test/invalid-email")
        public void invalidEmail() {
            throw new EmailNotValidException("El formato del correo electrónico no es válido: xxx");
        }
        @GetMapping("/test/user-not-found")
        public void userNotFound() {
            throw new UserNotFoundException("No existe ningun usuario con el correo x@y.z");
        }
        @GetMapping("/test/mail-failure")
        public void mailFailure() {
            throw new MailSendException("el servidor SMTP no responde");
        }
        @GetMapping("/test/no-resource")
        public void noResource() throws NoResourceFoundException {
            throw new NoResourceFoundException(HttpMethod.GET, "/v3/api-docs", "No static resource v3/api-docs.");
        }
        @GetMapping("/test/error")
        public void error() {
            throw new RuntimeException("boom");
        }
    }
}
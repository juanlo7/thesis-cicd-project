package es.umu.fium.pds.flowboard.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeIn;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "FlowBoard API",
                version = "v1",
                description = "API REST de FlowBoard"
        )
)
@SecurityScheme(
        name = "bearerAuth",
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT",
        in = SecuritySchemeIn.HEADER
)
public class OpenApiConfig {

    private static final String ERROR_SCHEMA = "#/components/schemas/ApiErrorResponseDTO";

    /**
     * Toda operación de tableros exige un token y puede fallar por un error interno, así que esas
     * dos respuestas se declaran una sola vez aquí en lugar de repetirlas en cada endpoint.
     */
    @Bean
    public OpenApiCustomizer respuestasComunesDeTableros() {
        return openApi -> openApi.getPaths().entrySet().stream()
                .filter(entrada -> entrada.getKey().startsWith("/api/app/v1/boards"))
                .flatMap(entrada -> entrada.getValue().readOperations().stream())
                .forEach(OpenApiConfig::anadirRespuestasDeError);
    }

    private static void anadirRespuestasDeError(Operation operacion) {
        ApiResponses respuestas = operacion.getResponses();
        if (respuestas == null) {
            respuestas = new ApiResponses();
            operacion.setResponses(respuestas);
        }
        respuestas.putIfAbsent("401", error("Token inválido o ausente"));
        respuestas.putIfAbsent("500", error("Error interno del servidor"));
    }

    private static ApiResponse error(String descripcion) {
        return new ApiResponse()
                .description(descripcion)
                .content(new Content().addMediaType(
                        "*/*", new MediaType().schema(new Schema<>().$ref(ERROR_SCHEMA))));
    }
}

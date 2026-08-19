package es.umu.fium.pds.flowboard.config;

import java.io.IOException;
import java.util.List;

import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

/**
 * Sirve la SPA de React y resuelve el fallback de rutas del enrutador de cliente.
 *
 * <p>Con enrutamiento en el lado del cliente, recargar la pagina en una ruta profunda (por ejemplo
 * {@code /boards/42}) hace que el navegador pida esa ruta al servidor, que no la conoce. Sin este
 * fallback la aplicacion desplegada daria 404 al recargar y las pruebas de sistema fallarian al
 * navegar directamente a una ruta concreta.
 *
 * <p>Los {@code @RestController} se resuelven en {@code RequestMappingHandlerMapping}, que tiene
 * precedencia sobre el manejador de recursos, de modo que {@code /api/**} nunca pasa por aqui
 * cuando existe el endpoint. La guarda de {@link #EXCLUDED_PREFIXES} cubre el caso contrario: una
 * ruta de API inexistente debe devolver 404, no el {@code index.html}.
 */
@Configuration
public class SpaWebConfig implements WebMvcConfigurer {

    private static final String INDEX_HTML = "META-INF/resources/index.html";

    /** Rutas que jamas deben caer en el fallback de la SPA. */
    private static final List<String> EXCLUDED_PREFIXES =
            List.of("api/", "v3/api-docs", "swagger-ui", "webjars/", "h2-console");

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/**")
                .addResourceLocations("classpath:/META-INF/resources/", "classpath:/static/")
                .resourceChain(true)
                .addResolver(new SpaFallbackResolver());
    }

    private static final class SpaFallbackResolver extends PathResourceResolver {

        @Override
        protected Resource getResource(String resourcePath, Resource location) throws IOException {
            Resource requested = location.createRelative(resourcePath);
            if (requested.exists() && requested.isReadable()) {
                return requested;
            }
            if (isExcluded(resourcePath)) {
                return null;
            }
            ClassPathResource index = new ClassPathResource(INDEX_HTML);
            return index.exists() ? index : null;
        }

        private static boolean isExcluded(String resourcePath) {
            return EXCLUDED_PREFIXES.stream().anyMatch(resourcePath::startsWith);
        }
    }
}

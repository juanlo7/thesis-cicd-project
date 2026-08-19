package es.umu.fium.pds.flowboard.client.core.Api;

import com.fasterxml.jackson.databind.ObjectMapper;
import es.umu.fium.pds.flowboard.client.model.Entities.AuthObject;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.concurrent.CompletableFuture;

public class ApiClient {
    private static final String BASE_URL = "http://localhost:8080/api";
    private final HttpClient httpClient = HttpClient.newHttpClient();
    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * Mét0do maestro para simplificar la lógica de las peticiones en el resto del cliente
     * @param method Mét0do http que queremos usar contra el endpoint indicado
     * @param endpoint Enpoint que queremos atacar
     * @param body Dto que enviamos a springboot
     * @param responseType Clase del dto que esperamos recibir
     * @return Promsesa con el tipo de la clase del dto que esperamos recibir
     * @param <T> Tipo de objeto que esperamos recibir
     */
    private <T> CompletableFuture<T> request(HttpMethod method, String endpoint, Object body, Class<T> responseType) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                //Parseamos el body de objeto a json
                HttpRequest.BodyPublisher bodyPublisher = (body != null)
                        ? HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body))
                        : HttpRequest.BodyPublishers.noBody();

                //Creamos la petición con la url, un header genérico, el mét0do indicado y el body que acabamos de parsear
                HttpRequest.Builder builder = HttpRequest.newBuilder()
                        .uri(URI.create(BASE_URL + endpoint))
                        .header("Content-Type", "application/json")
                        .method(method.name(), bodyPublisher);

                //Insertamos token si lo tenemos y no estamos en un endpoint de autentificacion
                if(SessionManager.isLoggedIn() && !endpoint.startsWith("/auth")){
                    if(SessionManager.getAccessToken()!=null) {
                        builder.header("Authorization", "Bearer " + SessionManager.getAccessToken());
                    }
                    else{
                        Boolean refreshed = refreshSession().join(); //El hilo espera a que se refresque la sesión
                        builder.header("Authorization", "Bearer " + SessionManager.getAccessToken());
                    }
                }
                HttpRequest request = builder.build();
                //Enviar petición http
                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                //Devolver respuesta parseada al dto esperado
                return processResponse(response, responseType);
            } catch (Exception e) {
                throw new RuntimeException(e.getMessage());
            }
        });
    }
    public <T> CompletableFuture<T> get(String endpoint, Class<T> res) {
        return request(HttpMethod.GET, endpoint, null, res);
    }

    public <T> CompletableFuture<T> post(String endpoint, Object body, Class<T> res) {
        return request(HttpMethod.POST, endpoint, body, res);
    }

    public <T> CompletableFuture<T> put(String endpoint, Object body, Class<T> res) {
        return request(HttpMethod.PUT, endpoint, body, res);
    }

    public <T> CompletableFuture<T> delete(String endpoint, Class<T> res) {
        return request(HttpMethod.DELETE, endpoint, null, res);
    }

    //Funcion auxiliar para parsear la respuesta de json a objeto dto de java. Si el código http no es 2xx se lanza excepción
    private <T> T processResponse(HttpResponse<String> response, Class<T> type) throws Exception {
        String body = response.body();
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            try {
                if (type == String.class) {
                    return type.cast(body);
                }
                return objectMapper.readValue(body, type);
            } catch (Exception e) {
                throw new RuntimeException("HTTP Error: " + response.statusCode() + " - " + body);
            }
        }
        if (type == Void.class) {
            return null;
        }
        if (type == String.class) {
            return type.cast(body);
        }
        if (body == null || body.isBlank()) {
            return null;
        }
        return objectMapper.readValue(body, type);
    }

    public CompletableFuture<Boolean> refreshSession() {
        String refreshToken = SessionManager.getRefreshToken();
        if (refreshToken == null) {
            return CompletableFuture.completedFuture(false);
        }

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/auth/refresh"))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + refreshToken)
                .method(HttpMethod.POST.name(), HttpRequest.BodyPublishers.noBody())
                .build();

        return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenApply(response -> {
                    try {
                        AuthObject parsedResponse = processResponse(response, AuthObject.class);
                        SessionManager.setAccessToken(parsedResponse.accessToken());
                        SessionManager.setRefreshToken(parsedResponse.refreshToken());
                        return true;
                    } catch (Exception e) {
                        System.err.println("No se ha podido refrescar la sesión: " + e.getMessage());
                        SessionManager.logout();
                        return false;
                    }
                }).exceptionally(ex -> {
                    System.err.println("Error de red al refrescar sesión: " + ex.getMessage());
                    return false;
                });
    }
}
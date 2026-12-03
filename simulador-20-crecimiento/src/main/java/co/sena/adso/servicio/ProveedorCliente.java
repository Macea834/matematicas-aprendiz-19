package co.sena.adso.servicio;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Component
public class ProveedorCliente {

    private static final String RUTA_POTENCIA = "/api/potencias/potencia";
    private static final long LIMITE_TOTAL_SEGUNDOS = 2;

    private static final ObjectMapper MAPPER = new ObjectMapper()
            .enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS)
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .enable(SerializationFeature.WRITE_BIGDECIMAL_AS_PLAIN);

    private final HttpClient cliente;
    private final URI destino;

    public ProveedorCliente(@Value("${proveedor.url}") String urlProveedor) {
        this.cliente = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .build();
        this.destino = URI.create(urlProveedor.replaceAll("/+$", "") + RUTA_POTENCIA);
    }

    /**
     * Pide al proveedor base^exponente y devuelve el campo resultado.
     * El límite de 2 segundos cubre toda la llamada: si se cumple, la llamada se cancela.
     *
     * @throws ProveedorRechazoException si el proveedor responde 400.
     * @throws ProveedorNoDisponibleException si responde cualquier código distinto de 200 y 400,
     *         si se supera el límite o si hay error de conexión.
     */
    public BigDecimal potencia(BigDecimal base, long exponente) {
        HttpRequest peticion = HttpRequest.newBuilder(destino)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(serializar(new SolicitudPotencia(base, exponente))))
                .build();

        CompletableFuture<HttpResponse<String>> llamada =
                cliente.sendAsync(peticion, HttpResponse.BodyHandlers.ofString());

        HttpResponse<String> respuesta;
        try {
            respuesta = llamada.get(LIMITE_TOTAL_SEGUNDOS, TimeUnit.SECONDS);
        } catch (TimeoutException e) {
            llamada.cancel(true);
            throw new ProveedorNoDisponibleException();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            llamada.cancel(true);
            throw new ProveedorNoDisponibleException();
        } catch (ExecutionException e) {
            // Conexión rechazada, host inexistente u otro error de red
            throw new ProveedorNoDisponibleException();
        }

        return switch (respuesta.statusCode()) {
            case 200 -> leerResultado(respuesta.body());
            case 400 -> throw new ProveedorRechazoException(leerMensaje(respuesta.body()));
            default -> throw new ProveedorNoDisponibleException();
        };
    }

    private static String serializar(SolicitudPotencia solicitud) {
        try {
            return MAPPER.writeValueAsString(solicitud);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("No se pudo serializar la solicitud al proveedor", e);
        }
    }

    private static BigDecimal leerResultado(String cuerpo) {
        try {
            RespuestaPotencia respuesta = MAPPER.readValue(cuerpo, RespuestaPotencia.class);
            if (respuesta == null || respuesta.resultado() == null) {
                throw new ProveedorNoDisponibleException();
            }
            return respuesta.resultado();
        } catch (JsonProcessingException e) {
            // 200 con un cuerpo que no cumple el contrato
            throw new ProveedorNoDisponibleException();
        }
    }

    private static String leerMensaje(String cuerpo) {
        try {
            ErrorProveedor error = MAPPER.readValue(cuerpo, ErrorProveedor.class);
            if (error != null && error.mensaje() != null) {
                return error.mensaje();
            }
        } catch (JsonProcessingException e) {
            // Se usa el mensaje por defecto
        }
        return "El proveedor rechazó la solicitud.";
    }

    /** Cuerpo enviado al proveedor: {"base": ..., "exponente": ...} */
    public record SolicitudPotencia(BigDecimal base, long exponente) {
    }

    /** Cuerpo 200 del proveedor: {"resultado": ...} */
    public record RespuestaPotencia(BigDecimal resultado) {
    }

    /** Cuerpo 400 del proveedor: {"codigo": ..., "mensaje": ...} */
    public record ErrorProveedor(String codigo, String mensaje) {
    }

    /** El proveedor respondió 400. El mensaje es el que envió el proveedor. */
    public static class ProveedorRechazoException extends RuntimeException {
        public ProveedorRechazoException(String mensaje) {
            super(mensaje);
        }
    }

    /** El proveedor no respondió a tiempo o respondió algo no contemplado en el contrato. */
    public static class ProveedorNoDisponibleException extends RuntimeException {
        public ProveedorNoDisponibleException() {
            super("El servicio de matemáticas no respondió.");
        }
    }
}
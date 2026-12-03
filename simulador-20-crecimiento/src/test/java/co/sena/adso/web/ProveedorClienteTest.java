
package co.sena.adso.web;

import co.sena.adso.servicio.ProveedorCliente;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class ProveedorClienteTest {

    private HttpServer servidor;
    private ProveedorCliente proveedor;

    @BeforeEach
    void configurar() throws IOException {
        servidor = HttpServer.create(
                new InetSocketAddress("localhost", 0), 0);

        servidor.start();

        int puerto = servidor.getAddress().getPort();

        proveedor = new ProveedorCliente(
                "http://localhost:" + puerto);
    }

    @AfterEach
    void cerrar() {
        if (servidor != null) {
            servidor.stop(0);
        }
    }

    @Test
    void proveedorResponde200DevuelveResultado() {

        servidor.createContext("/api/potencias/potencia", intercambio -> {
            String respuesta = "{\"resultado\":1.538624}";

            byte[] datos = respuesta.getBytes(StandardCharsets.UTF_8);

            intercambio.getResponseHeaders().set(
                    "Content-Type", "application/json");

            intercambio.sendResponseHeaders(200, datos.length);
            intercambio.getResponseBody().write(datos);
            intercambio.close();
        });

        BigDecimal resultado = proveedor.potencia(
                new BigDecimal("1.09"), 5);

        assertEquals(
                new BigDecimal("1.538624"), resultado);
    }

    @Test
    void proveedorResponde400LanzaExcepcionDeRechazo() {

        servidor.createContext("/api/potencias/potencia", intercambio -> {
            String respuesta = """
                {"mensaje":"Exponente fuera de rango"}
                """;

            byte[] datos = respuesta.getBytes(StandardCharsets.UTF_8);

            intercambio.getResponseHeaders().set(
                    "Content-Type", "application/json");

            intercambio.sendResponseHeaders(400, datos.length);
            intercambio.getResponseBody().write(datos);
            intercambio.close();
        });

        assertThrows(
                ProveedorCliente.ProveedorRechazoException.class,
                () -> proveedor.potencia(new BigDecimal("1.09"), 20)
        );
    }

    @Test
    void proveedorResponde500LanzaExcepcionNoDisponible() {

        servidor.createContext("/api/potencias/potencia", intercambio -> {
            String respuesta = "{\"mensaje\":\"Error interno del proveedor\"}";

            byte[] datos = respuesta.getBytes(StandardCharsets.UTF_8);

            intercambio.sendResponseHeaders(500, datos.length);
            intercambio.getResponseBody().write(datos);
            intercambio.close();
        });

        assertThrows(
                ProveedorCliente.ProveedorNoDisponibleException.class,
                () -> proveedor.potencia(new BigDecimal("1.09"), 5)
        );
    }

    @Test
    void proveedorNoDisponibleLanzaExcepcion() {

        int puerto = servidor.getAddress().getPort();

        servidor.stop(0);
        servidor = null;

        proveedor = new ProveedorCliente(
                "http://localhost:" + puerto
        );

        assertThrows(
                ProveedorCliente.ProveedorNoDisponibleException.class,
                () -> proveedor.potencia(new BigDecimal("1.09"), 5)
        );
    }

    @Test
    void proveedorTardaMasDeDosSegundosLanzaTimeout() {

        servidor.createContext("/api/potencias/potencia", intercambio -> {

            try {
                Thread.sleep(2500);

                String respuesta = "{\"resultado\":1.538624}";
                byte[] datos = respuesta.getBytes(StandardCharsets.UTF_8);

                intercambio.sendResponseHeaders(200, datos.length);
                intercambio.getResponseBody().write(datos);

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();

            } finally {
                intercambio.close();
            }
        });

        assertThrows(
                ProveedorCliente.ProveedorNoDisponibleException.class,
                () -> proveedor.potencia(new BigDecimal("1.09"), 5)
        );
    }

    @Test
    void proveedorRespondeJsonInvalidoLanzaExcepcion() {

        servidor.createContext("/api/potencias/potencia", intercambio -> {

            String respuesta = "esto no es un JSON valido";

            byte[] datos = respuesta.getBytes(StandardCharsets.UTF_8);

            intercambio.sendResponseHeaders(200, datos.length);
            intercambio.getResponseBody().write(datos);
            intercambio.close();
        });

        assertThrows(
                ProveedorCliente.ProveedorNoDisponibleException.class,
                () -> proveedor.potencia(new BigDecimal("1.09"), 5)
        );
    }

    @Test
    void proveedorRespondeSinResultadoLanzaExcepcion() {

        servidor.createContext("/api/potencias/potencia", intercambio -> {

            String respuesta = "{\"mensaje\":\"Respuesta incompleta\"}";

            byte[] datos = respuesta.getBytes(StandardCharsets.UTF_8);

            intercambio.sendResponseHeaders(200, datos.length);
            intercambio.getResponseBody().write(datos);
            intercambio.close();
        });

        assertThrows(
                ProveedorCliente.ProveedorNoDisponibleException.class,
                () -> proveedor.potencia(new BigDecimal("1.09"), 5)
        );
    }

    @Test
    void enviaBaseYExponenteCorrectamente() {

        servidor.createContext("/api/potencias/potencia", intercambio -> {

            String solicitud = new String(
                    intercambio.getRequestBody().readAllBytes(),
                    StandardCharsets.UTF_8
            );

            assertTrue(solicitud.contains("\"base\":1.09"));
            assertTrue(solicitud.contains("\"exponente\":5"));

            String respuesta = "{\"resultado\":1.538624}";
            byte[] datos = respuesta.getBytes(StandardCharsets.UTF_8);

            intercambio.sendResponseHeaders(200, datos.length);
            intercambio.getResponseBody().write(datos);
            intercambio.close();
        });

        proveedor.potencia(new BigDecimal("1.09"), 5);
    }
}

package co.sena.adso.servicio;

import co.sena.adso.dto.CrecimientoResponse;
import co.sena.adso.servicio.CrecimientoService;
import co.sena.adso.servicio.ProveedorCliente;
import co.sena.adso.web.ManejadorErrores;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CrecimientoServiceTest {

    @Mock
    private ProveedorCliente proveedor;

    private CrecimientoService servicio;

    @BeforeEach
    void configurar() {
        servicio = new CrecimientoService(proveedor);
    }

    @Test
    void calculaCrecimientoCorrectamente() {

            when(proveedor.potencia(
                    new BigDecimal("1.10"), 5))
                    .thenReturn(new BigDecimal("1.610510"));

            String solicitud = """
            {
                "poblacionInicial": 1000,
                "tasaAnual": 10,
                "anios": 5
            }
            """;

            CrecimientoResponse respuesta = servicio.simular(solicitud);

            assertEquals(
                    new BigDecimal("1.610510"),
                    respuesta.factor()
            );

            assertEquals(1611, respuesta.poblacionFinal());

            verify(proveedor).potencia(new BigDecimal("1.10"), 5);
    }

    @Test
    void poblacionInicialCeroLanzaSolicitudInvalida() {

        String solicitud = """
            {
                "poblacionInicial": 0,
                "tasaAnual": 10,
                "anios": 5
            }
            """;

        assertThrows(
                ManejadorErrores.NegocioException.class,
                () -> servicio.simular(solicitud)
        );

        verifyNoInteractions(proveedor);
    }

    @Test
    void poblacionInicialNegativaLanzaSolicitudInvalida() {

        String solicitud = """
            {
                "poblacionInicial": -100,
                "tasaAnual": 10,
                "anios": 5
            }
            """;

        assertThrows(
                ManejadorErrores.NegocioException.class,
                () -> servicio.simular(solicitud)
        );

        verifyNoInteractions(proveedor);
    }

    @Test
    void faltaCampoAniosLanzaSolicitudInvalida() {

        String solicitud = """
            {
                "poblacionInicial": 1000,
                "tasaAnual": 10
            }
            """;

        assertThrows(
                ManejadorErrores.NegocioException.class,
                () -> servicio.simular(solicitud)
        );

        verifyNoInteractions(proveedor);
    }

    @Test
    void tasaAnualConTextoLanzaSolicitudInvalida() {

        String solicitud = """
            {
                "poblacionInicial": 1000,
                "tasaAnual": "diez",
                "anios": 5
            }
            """;

        assertThrows(
                ManejadorErrores.NegocioException.class,
                () -> servicio.simular(solicitud)
        );

        verifyNoInteractions(proveedor);
    }

    @Test
    void jsonInvalidoLanzaSolicitudInvalida() {

        String solicitud = """
            {
                poblacionInicial: 1000,
                tasaAnual: 10,
                anios: 5
            }
            """;

        assertThrows(
                ManejadorErrores.NegocioException.class,
                () -> servicio.simular(solicitud)
        );

        verifyNoInteractions(proveedor);
    }

    @Test
    void aniosCeroSeEnviaAlProveedorSinValidacion() {

        when(proveedor.potencia(
                new BigDecimal("1.10"), 0))
                .thenReturn(BigDecimal.ONE);

        String solicitud = """
            {
                "poblacionInicial": 1000,
                "tasaAnual": 10,
                "anios": 0
            }
            """;

        CrecimientoResponse respuesta = servicio.simular(solicitud);

        assertEquals(BigDecimal.ONE, respuesta.factor());
        assertEquals(1000, respuesta.poblacionFinal());

        verify(proveedor).potencia(new BigDecimal("1.10"), 0);
    }

    @Test
    void aniosNegativosSeEnviaAlProveedorSinValidacion() {

        when(proveedor.potencia(
                new BigDecimal("1.10"), -2))
                .thenReturn(new BigDecimal("0.826446"));

        String solicitud = """
            {
                "poblacionInicial": 1000,
                "tasaAnual": 10,
                "anios": -2
            }
            """;

        CrecimientoResponse respuesta = servicio.simular(solicitud);

        assertEquals(
                new BigDecimal("0.826446"),
                respuesta.factor()
        );

        assertEquals(826, respuesta.poblacionFinal());

        verify(proveedor).potencia(new BigDecimal("1.10"), -2);
    }
}
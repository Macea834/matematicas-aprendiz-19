package co.sena.adso.web;

import co.sena.adso.dto.CrecimientoResponse;
import co.sena.adso.servicio.CrecimientoService;
import co.sena.adso.servicio.ProveedorCliente;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(CrecimientoController.class)
@Import(ManejadorErrores.class)
class CrecimientoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CrecimientoService servicio;

    @Test
    void solicitudCorrectaDevuelve200() throws Exception {

        when(servicio.simular(anyString()))
                .thenReturn(new CrecimientoResponse(
                        new BigDecimal("1.610510"), 1611));

        mockMvc.perform(post("/api/simulador/crecimiento")
                        .contentType("application/json")
                        .content("""
                                {
                                    "poblacionInicial": 1000,
                                    "tasaAnual": 10,
                                    "anios": 5
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.factor").value(1.610510))
                .andExpect(jsonPath("$.poblacionFinal").value(1611));
    }

    @Test
    void solicitudInvalidaDevuelve400() throws Exception {

        when(servicio.simular(anyString()))
                .thenThrow(new ManejadorErrores.NegocioException(
                        "SOLICITUD_INVALIDA",
                        "La solicitud no es válida."
                ));

        mockMvc.perform(post("/api/simulador/crecimiento")
                        .contentType("application/json")
                        .content("""
                            {
                                "poblacionInicial": 0,
                                "tasaAnual": 10,
                                "anios": 5
                            }
                            """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("SOLICITUD_INVALIDA"));
    }

    @Test
    void proveedorRechazaDatosDevuelve422() throws Exception {

        when(servicio.simular(anyString()))
                .thenThrow(new co.sena.adso.servicio.ProveedorCliente.ProveedorRechazoException(
                        "La operación fue rechazada por el proveedor."
                ));

        mockMvc.perform(post("/api/simulador/crecimiento")
                        .contentType("application/json")
                        .content("""
                            {
                                "poblacionInicial": 1000,
                                "tasaAnual": 10,
                                "anios": 5
                            }
                            """))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.codigo").value("DATOS_RECHAZADOS"));
    }

    @Test
    void proveedorNoDisponibleDevuelve503() throws Exception {

        ProveedorCliente.ProveedorNoDisponibleException excepcion =
                mock(ProveedorCliente.ProveedorNoDisponibleException.class);

        when(excepcion.getMessage())
                .thenReturn("El proveedor no está disponible.");

        when(servicio.simular(anyString()))
                .thenThrow(excepcion);

        mockMvc.perform(post("/api/simulador/crecimiento")
                        .contentType("application/json")
                        .content("""
                            {
                                "poblacionInicial": 1000,
                                "tasaAnual": 10,
                                "anios": 5
                            }
                            """))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.codigo").value("PROVEEDOR_NO_DISPONIBLE"));
    }
}
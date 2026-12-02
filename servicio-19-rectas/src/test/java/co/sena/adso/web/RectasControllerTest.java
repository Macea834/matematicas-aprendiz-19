package co.sena.adso.web;

import co.sena.adso.servicio.RectasService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import co.sena.adso.servicio.PendienteService;
import co.sena.adso.web.PendienteController;

import java.math.BigDecimal;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({RectasController.class, PendienteController.class})
@Import({RectasService.class, PendienteService.class})
class RectasControllerTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void cuerpoNullResponde400SolicitudInvalida() throws Exception {
        mvc.perform(post("/api/rectas/distancia")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("null"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("SOLICITUD_INVALIDA"));
    }

    @Test
    void limiteInclusivoEnXResponde200() throws Exception {
        mvc.perform(post("/api/rectas/distancia")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"p1\":{\"x\":1000000,\"y\":0},\"p2\":{\"x\":0,\"y\":0}}"))
                .andExpect(status().isOk());
    }

    @Test
    void xFueraDeRangoResponde400() throws Exception {
        mvc.perform(post("/api/rectas/distancia")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"p1\":{\"x\":1000001,\"y\":0},\"p2\":{\"x\":0,\"y\":0}}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("FUERA_DE_RANGO"));
    }

    @Test
    void yFueraDeRangoEnP2Responde400() throws Exception {
        mvc.perform(post("/api/rectas/distancia")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"p1\":{\"x\":0,\"y\":0},\"p2\":{\"x\":0,\"y\":-1000001}}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("FUERA_DE_RANGO"));
    }

    @Test
    void xConTextoResponde400() throws Exception {
        mvc.perform(post("/api/rectas/distancia")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"p1\":{\"x\":\"abc\",\"y\":0},\"p2\":{\"x\":0,\"y\":0}}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("SOLICITUD_INVALIDA"));
    }

    @Test
    void faltaYEnP1Responde400() throws Exception {
        mvc.perform(post("/api/rectas/distancia")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"p1\":{\"x\":0},\"p2\":{\"x\":0,\"y\":0}}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("SOLICITUD_INVALIDA"));
    }

    @Test
    void redondeoHalfUpRespondeCorrectamente() throws Exception {
        mvc.perform(post("/api/rectas/distancia")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"p1\":{\"x\":0,\"y\":0},\"p2\":{\"x\":1.23455,\"y\":0}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.distancia").value(new BigDecimal("1.2346")));
    }

    @Test
    void redondeoPendienteHalfUpRespondeCorrectamente() throws Exception {
        mvc.perform(post("/api/rectas/pendiente")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"p1\":{\"x\":0,\"y\":0},\"p2\":{\"x\":1,\"y\":1.23465}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pendiente").value(new BigDecimal("1.2347")));
    }

    @Test
    void xIgualRespondePendienteIndefinida() throws Exception {
        mvc.perform(post("/api/rectas/pendiente")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"p1\":{\"x\":2,\"y\":0},\"p2\":{\"x\":2,\"y\":5}}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("PENDIENTE_INDEFINIDA"));
    }

    @Test
    void pendienteFueraDeRangoResponde400() throws Exception {
        mvc.perform(post("/api/rectas/pendiente")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"p1\":{\"x\":1000001,\"y\":0},\"p2\":{\"x\":0,\"y\":1}}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("FUERA_DE_RANGO"));
    }

    @Test
    void pendienteConTipoIncorrectoResponde400() throws Exception {
        mvc.perform(post("/api/rectas/pendiente")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"p1\":{\"x\":\"abc\",\"y\":0},\"p2\":{\"x\":4,\"y\":11}}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("SOLICITUD_INVALIDA"));
    }
}
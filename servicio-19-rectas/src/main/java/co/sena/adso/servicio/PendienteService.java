package co.sena.adso.servicio;

import co.sena.adso.dto.PendienteRequest;
import co.sena.adso.dto.PendienteResponse;
import co.sena.adso.web.ManejadorErrores.NegocioException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
public class PendienteService {

    private static final ObjectMapper MAPPER = new ObjectMapper()
            .enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS)
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);

    private static final BigDecimal LIMITE = new BigDecimal("1000000");
    private static final int DECIMALES = 4;

    public PendienteResponse calcularPendiente(String cuerpo) {
        PendienteRequest solicitud = parsear(cuerpo);

        BigDecimal x1 = leerCoordenada(solicitud.p1(), "x");
        BigDecimal y1 = leerCoordenada(solicitud.p1(), "y");
        BigDecimal x2 = leerCoordenada(solicitud.p2(), "x");
        BigDecimal y2 = leerCoordenada(solicitud.p2(), "y");

        // Orden pendiente de confirmar con el instructor (ver sección 4)
        for (BigDecimal coordenada : List.of(x1, y1, x2, y2)) {
            if (coordenada.abs().compareTo(LIMITE) > 0) {
                throw new NegocioException("FUERA_DE_RANGO",
                        "Alguna coordenada supera 1000000 en valor absoluto.");
            }
        }

        BigDecimal dx = x2.subtract(x1);
        if (dx.signum() == 0) {
            throw new NegocioException("PENDIENTE_INDEFINIDA",
                    "Los dos puntos tienen la misma coordenada x; la pendiente no está definida.");
        }

        BigDecimal dy = y2.subtract(y1);
        BigDecimal pendiente = dy.divide(dx, DECIMALES, RoundingMode.HALF_UP);

        return new PendienteResponse(pendiente);
    }

    private PendienteRequest parsear(String cuerpo) {
        if (cuerpo == null) {
            throw solicitudInvalida();
        }
        final PendienteRequest solicitud;
        try {
            solicitud = MAPPER.readValue(cuerpo, PendienteRequest.class);
        } catch (JsonProcessingException e) {
            throw solicitudInvalida();
        }
        if (solicitud == null) {
            throw solicitudInvalida();
        }
        return solicitud;
    }

    private static BigDecimal leerCoordenada(JsonNode punto, String campo) {
        if (punto == null || !punto.isObject()) {
            throw solicitudInvalida();
        }
        JsonNode valor = punto.get(campo);
        if (valor == null || !valor.isNumber()) {
            throw solicitudInvalida();
        }
        return valor.decimalValue();
    }

    private static NegocioException solicitudInvalida() {
        return new NegocioException("SOLICITUD_INVALIDA",
                "Falta un campo obligatorio o algún campo tiene un tipo incorrecto.");
    }
}
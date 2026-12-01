package co.sena.adso.servicio;

import co.sena.adso.dto.DistanciaRequest;
import co.sena.adso.dto.DistanciaResponse;
import co.sena.adso.web.ManejadorErrores.NegocioException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.List;

@Service
public class RectasService {

    // Parser propio: los decimales se leen como BigDecimal, no como double.
    // FAIL_ON_UNKNOWN_PROPERTIES desactivado para igualar el comportamiento por defecto de Spring Boot.
    private static final ObjectMapper MAPPER = new ObjectMapper()
            .enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS)
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);

    private static final BigDecimal LIMITE = new BigDecimal("1000000");
    private static final MathContext CONTEXTO_RAIZ = new MathContext(40, RoundingMode.HALF_UP);
    private static final int DECIMALES = 4;

    public DistanciaResponse calcularDistancia(String cuerpo) {
        DistanciaRequest solicitud = parsear(cuerpo);

        // Primero presencia y tipo de los cuatro campos (regla 3)
        BigDecimal x1 = leerCoordenada(solicitud.p1(), "x");
        BigDecimal y1 = leerCoordenada(solicitud.p1(), "y");
        BigDecimal x2 = leerCoordenada(solicitud.p2(), "x");
        BigDecimal y2 = leerCoordenada(solicitud.p2(), "y");

        // Después el rango (regla 1 y 4)
        for (BigDecimal coordenada : List.of(x1, y1, x2, y2)) {
            if (coordenada.abs().compareTo(LIMITE) > 0) {
                throw new NegocioException("FUERA_DE_RANGO",
                        "Alguna coordenada supera 1000000 en valor absoluto.");
            }
        }

        // Regla 2 y 5: todo en BigDecimal; el redondeo solo al final
        BigDecimal dx = x2.subtract(x1);
        BigDecimal dy = y2.subtract(y1);
        BigDecimal cuadrado = dx.multiply(dx).add(dy.multiply(dy));
        BigDecimal distancia = cuadrado.sqrt(CONTEXTO_RAIZ)
                .setScale(DECIMALES, RoundingMode.HALF_UP);

        return new DistanciaResponse(distancia);
    }

    private DistanciaRequest parsear(String cuerpo) {
        if (cuerpo == null) {
            throw solicitudInvalida();
        }
        final DistanciaRequest solicitud;
        try {
            solicitud = MAPPER.readValue(cuerpo, DistanciaRequest.class);
        } catch (JsonProcessingException e) {
            throw solicitudInvalida();
        }
        // El JSON "null" se deserializa como null sin lanzar excepción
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
package co.sena.adso.servicio;

import co.sena.adso.dto.CrecimientoRequest;
import co.sena.adso.dto.CrecimientoResponse;
import co.sena.adso.web.ManejadorErrores.NegocioException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
public class CrecimientoService {

    private static final ObjectMapper MAPPER = new ObjectMapper()
            .enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS)
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);

    private final ProveedorCliente proveedor;

    public CrecimientoService(ProveedorCliente proveedor) {
        this.proveedor = proveedor;
    }

    public CrecimientoResponse simular(String cuerpo) {
        CrecimientoRequest solicitud = parsear(cuerpo);

        // Presencia y tipo de los tres campos (SOLICITUD_INVALIDA)
        JsonNode poblacionNodo = solicitud.poblacionInicial();
        JsonNode tasaNodo = solicitud.tasaAnual();
        JsonNode aniosNodo = solicitud.anios();

        if (poblacionNodo == null || !poblacionNodo.isIntegralNumber() || !poblacionNodo.canConvertToLong()) {
            throw solicitudInvalida();
        }
        if (tasaNodo == null || !tasaNodo.isNumber()) {
            throw solicitudInvalida();
        }
        if (aniosNodo == null || !aniosNodo.isIntegralNumber() || !aniosNodo.canConvertToLong()) {
            throw solicitudInvalida();
        }

        long poblacionInicial = poblacionNodo.longValue();
        BigDecimal tasaAnual = tasaNodo.decimalValue();
        long anios = aniosNodo.longValue();

        // Única validación propia de valores: poblacionInicial > 0. No se llama al proveedor si falla.
        if (poblacionInicial <= 0) throw solicitudInvalida();

        // base = 1 + tasaAnual / 100. movePointLeft(2) divide entre 100 sin perder precisión.
        BigDecimal base = BigDecimal.ONE.add(tasaAnual.movePointLeft(2));

        BigDecimal factor = proveedor.potencia(base, anios);

        // poblacionFinal = poblacionInicial × factor, redondeado al entero más cercano (HALF_UP)
        long poblacionFinal = new BigDecimal(poblacionInicial)
                .multiply(factor)
                .setScale(0, RoundingMode.HALF_UP)
                .longValue();

        return new CrecimientoResponse(factor, poblacionFinal);
    }

    private CrecimientoRequest parsear(String cuerpo) {
        if (cuerpo == null) {
            throw solicitudInvalida();
        }
        final CrecimientoRequest solicitud;
        try {
            solicitud = MAPPER.readValue(cuerpo, CrecimientoRequest.class);
        } catch (JsonProcessingException e) {
            throw solicitudInvalida();
        }
        // El JSON "null" se deserializa como null sin lanzar excepción
        if (solicitud == null) {
            throw solicitudInvalida();
        }
        return solicitud;
    }

    private static NegocioException solicitudInvalida() {
        return new NegocioException("SOLICITUD_INVALIDA",
                "Falta un campo obligatorio o algún campo tiene un tipo incorrecto.");
    }
}
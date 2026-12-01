package co.sena.adso.web;

import co.sena.adso.dto.DistanciaResponse;
import co.sena.adso.servicio.RectasService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/rectas")
public class RectasController {

    private final RectasService servicio;

    public RectasController(RectasService servicio) {
        this.servicio = servicio;
    }

    // El cuerpo llega como String para que el servicio lo parsee con BigDecimal.
    @PostMapping(value = "/distancia", produces = MediaType.APPLICATION_JSON_VALUE)
    public DistanciaResponse distancia(@RequestBody String cuerpo) {
        return servicio.calcularDistancia(cuerpo);
    }
}
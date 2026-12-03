package co.sena.adso.web;

import co.sena.adso.dto.CrecimientoResponse;
import co.sena.adso.servicio.CrecimientoService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/simulador")
public class CrecimientoController {

    private final CrecimientoService servicio;

    public CrecimientoController(CrecimientoService servicio) {
        this.servicio = servicio;
    }

    @PostMapping(value = "/crecimiento", produces = MediaType.APPLICATION_JSON_VALUE)
    public CrecimientoResponse simular(@RequestBody String cuerpo) {
        return servicio.simular(cuerpo);
    }
}
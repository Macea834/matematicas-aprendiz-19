package co.sena.adso.web;

import co.sena.adso.dto.PendienteResponse;
import co.sena.adso.servicio.PendienteService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/rectas")
public class PendienteController {

    private final PendienteService servicio;

    public PendienteController(PendienteService servicio) {
        this.servicio = servicio;
    }

    @PostMapping(value = "/pendiente", produces = MediaType.APPLICATION_JSON_VALUE)
    public PendienteResponse pendiente(@RequestBody String cuerpo) {
        return servicio.calcularPendiente(cuerpo);
    }
}
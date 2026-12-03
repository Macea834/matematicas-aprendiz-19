package co.sena.adso.web;

import co.sena.adso.servicio.ProveedorCliente.ProveedorNoDisponibleException;
import co.sena.adso.servicio.ProveedorCliente.ProveedorRechazoException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ManejadorErrores {

    /** Cuerpo de error: {"codigo": "...", "mensaje": "..."} */
    public record ErrorRespuesta(String codigo, String mensaje) {
    }

    /** Error de validación propio del simulador (400, sin llamar al proveedor). */
    public static class NegocioException extends RuntimeException {
        private final String codigo;

        public NegocioException(String codigo, String mensaje) {
            super(mensaje);
            this.codigo = codigo;
        }

        public String getCodigo() {
            return codigo;
        }
    }

    @ExceptionHandler(NegocioException.class)
    public ResponseEntity<ErrorRespuesta> manejarNegocio(NegocioException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErrorRespuesta(ex.getCodigo(), ex.getMessage()));
    }

    /** Cuerpo vacío o que Spring no puede leer. */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorRespuesta> manejarNoLegible(HttpMessageNotReadableException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErrorRespuesta("SOLICITUD_INVALIDA",
                        "Falta un campo obligatorio o algún campo tiene un tipo incorrecto."));
    }

    /** El proveedor respondió 400: el simulador responde 422 con su mensaje. */
    @ExceptionHandler(ProveedorRechazoException.class)
    public ResponseEntity<ErrorRespuesta> manejarRechazo(ProveedorRechazoException ex) {
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
                .body(new ErrorRespuesta("DATOS_RECHAZADOS", ex.getMessage()));
    }

    /** Timeout, error de red o respuesta distinta de 200 y 400 del proveedor: 503. */
    @ExceptionHandler(ProveedorNoDisponibleException.class)
    public ResponseEntity<ErrorRespuesta> manejarNoDisponible(ProveedorNoDisponibleException ex) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(new ErrorRespuesta("PROVEEDOR_NO_DISPONIBLE", ex.getMessage()));
    }
}
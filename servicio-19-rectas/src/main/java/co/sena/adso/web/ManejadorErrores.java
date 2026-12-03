package co.sena.adso.web;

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

    /** Excepción de negocio con el código de error del contrato. */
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

    /** Cuerpo vacío o que no es JSON legible por Spring. */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorRespuesta> manejarNoLegible(HttpMessageNotReadableException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErrorRespuesta("SOLICITUD_INVALIDA",
                        "Falta un campo obligatorio o algún campo tiene un tipo incorrecto."));
    }
}
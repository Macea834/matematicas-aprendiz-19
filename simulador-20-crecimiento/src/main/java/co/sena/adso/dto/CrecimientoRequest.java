package co.sena.adso.dto;

import com.fasterxml.jackson.databind.JsonNode;

/**
 * Cuerpo de la solicitud. Los campos se dejan como JsonNode para validar
 * presencia y tipo antes de usarlos (Jackson no convierte strings).
 */
public record CrecimientoRequest(JsonNode poblacionInicial, JsonNode tasaAnual, JsonNode anios) {
}
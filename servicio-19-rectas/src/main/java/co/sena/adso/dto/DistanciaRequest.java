package co.sena.adso.dto;

import com.fasterxml.jackson.databind.JsonNode;

/**
 * Cuerpo de la solicitud. Los puntos se dejan como JsonNode para poder
 * comprobar el tipo de cada campo antes de usarlo (Jackson no convierte strings).
 * Un campo ausente llega como null; un null de JSON llega como NullNode.
 */
public record DistanciaRequest(JsonNode p1, JsonNode p2) {
}
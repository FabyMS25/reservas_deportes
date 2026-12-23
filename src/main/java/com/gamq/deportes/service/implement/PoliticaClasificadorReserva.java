package com.gamq.deportes.service.implement;

import java.util.Locale;
import java.util.Set;

/** Classifier names allowed for new bookings. Keep aligned with the frontend configuration. */
final class PoliticaClasificadorReserva {
    static final String EVENTO = "RESERVA CAMPOS DEPORTIVOS POR EVENTO";
    private static final Set<String> PUNTUALES = Set.of(EVENTO,
            "RESERVA CAMPOS DEPORTIVOS POR PERSONA", "RESERVA CAMPOS DEPORTIVOS POR HORA");
    private static final Set<String> RECURRENTES = Set.of("RESERVA CAMPOS DEPORTIVOS POR MENSUALIDAD");

    static boolean permite(String tipo, String nombre) {
        if (tipo == null || nombre == null) return false;
        String normalizado = nombre.trim().toUpperCase(Locale.ROOT);
        if ("puntual".equalsIgnoreCase(tipo) || "puntual_resagada".equalsIgnoreCase(tipo))
            return PUNTUALES.contains(normalizado);
        if ("recurrente".equalsIgnoreCase(tipo)) return RECURRENTES.contains(normalizado);
        return false;
    }
}

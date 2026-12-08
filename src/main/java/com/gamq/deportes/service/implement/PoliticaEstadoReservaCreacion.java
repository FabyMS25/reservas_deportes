package com.gamq.deportes.service.implement;

import com.gamq.deportes.dto.ReservaDto;
import com.gamq.deportes.model.CampoDeportivo;

/** Validates the state selected by the client without changing it. */
final class PoliticaEstadoReservaCreacion {
    private PoliticaEstadoReservaCreacion() {}

    static void validar(ReservaDto dto, CampoDeportivo campo, boolean contribuyente) {
        String tipo = dto.getTipoReserva();
        if ("periodo".equalsIgnoreCase(tipo)) {
            if (!"PENDIENTE".equalsIgnoreCase(dto.getEstadoReserva())
                    || !"APROBADA".equalsIgnoreCase(dto.getEstadoValidacion())) {
                throw new IllegalArgumentException("La mensualidad debe registrarse pendiente y aprobada");
            }
            return;
        }
        boolean reservaDeCampo = "puntual".equalsIgnoreCase(tipo)
                || "recurrente".equalsIgnoreCase(tipo);
        if (!reservaDeCampo || !contribuyente
                || campo == null || !Boolean.TRUE.equals(campo.getRequiereAprobacion())) {
            return;
        }
        if (!"SOLICITADA".equalsIgnoreCase(dto.getEstadoReserva())
                || !"PENDIENTE".equalsIgnoreCase(dto.getEstadoValidacion())) {
            throw new IllegalArgumentException("El campo requiere que la reserva sea una solicitud pendiente de aprobación");
        }
    }
}

package com.gamq.deportes.service.implement;

import com.gamq.deportes.dto.ReservaDto;
import com.gamq.deportes.model.CampoDeportivo;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PoliticaEstadoReservaCreacionTest {
    private ReservaDto dto(String tipo, String estado, String validacion) {
        ReservaDto dto = new ReservaDto();
        dto.setTipoReserva(tipo);
        dto.setEstadoReserva(estado);
        dto.setEstadoValidacion(validacion);
        return dto;
    }

    @Test
    void mensualidadDirectaNoDependeDeLaAprobacionDelCampo() {
        CampoDeportivo campo = new CampoDeportivo();
        campo.setRequiereAprobacion(true);
        ReservaDto dto = dto("periodo", "PENDIENTE", "APROBADA");
        assertDoesNotThrow(() -> PoliticaEstadoReservaCreacion.validar(dto, campo, true));
        assertEquals("PENDIENTE", dto.getEstadoReserva());
        assertEquals("APROBADA", dto.getEstadoValidacion());
        ReservaDto incorrecta = dto("periodo", "SOLICITADA", "PENDIENTE");
        assertThrows(IllegalArgumentException.class,
                () -> PoliticaEstadoReservaCreacion.validar(incorrecta, campo, true));
        assertEquals("SOLICITADA", incorrecta.getEstadoReserva());
    }

    @Test
    void aprobacionSoloAplicaAPuntualesYRecurrentes() {
        CampoDeportivo campo = new CampoDeportivo();
        campo.setRequiereAprobacion(true);
        for (String tipo : new String[]{"puntual", "recurrente"}) {
            ReservaDto directa = dto(tipo, "PENDIENTE", "APROBADA");
            assertThrows(IllegalArgumentException.class,
                    () -> PoliticaEstadoReservaCreacion.validar(directa, campo, true));
            assertEquals("PENDIENTE", directa.getEstadoReserva());
            assertDoesNotThrow(() -> PoliticaEstadoReservaCreacion.validar(
                    dto(tipo, "SOLICITADA", "PENDIENTE"), campo, true));
            assertDoesNotThrow(() -> PoliticaEstadoReservaCreacion.validar(directa, campo, false));
        }
        for (String tipo : new String[]{"borderoux", "puntual_resagada"}) {
            ReservaDto directa = dto(tipo, "PENDIENTE", "APROBADA");
            assertDoesNotThrow(() -> PoliticaEstadoReservaCreacion.validar(directa, campo, true));
        }
    }

    @Test
    void reservaGratuitaSigueLaAprobacionDelCampo() {
        CampoDeportivo campo = new CampoDeportivo();
        campo.setRequiereAprobacion(true);
        ReservaDto gratuita = dto("puntual", "PENDIENTE", "APROBADA");
        gratuita.setEsReservaGratuita(true);
        assertThrows(IllegalArgumentException.class,
                () -> PoliticaEstadoReservaCreacion.validar(gratuita, campo, true));
        ReservaDto solicitud = dto("puntual", "SOLICITADA", "PENDIENTE");
        solicitud.setEsReservaGratuita(true);
        assertDoesNotThrow(() -> PoliticaEstadoReservaCreacion.validar(solicitud, campo, true));
        assertDoesNotThrow(() -> PoliticaEstadoReservaCreacion.validar(gratuita, campo, false));
        campo.setRequiereAprobacion(false);
        assertDoesNotThrow(() -> PoliticaEstadoReservaCreacion.validar(
                dto("recurrente", "PENDIENTE", "APROBADA"), campo, true));
    }
}

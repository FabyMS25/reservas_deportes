package com.gamq.deportes.dto;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TarifaTipoCobroTest {
    @Test void permiteMensualidadYSesionYRechazaPorClub() {
        TarifaDto tarifa = new TarifaDto();
        for (String tipo : new String[]{"mensualidad", "por_sesion", "por_hora", "por_persona", "por_evento"}) {
            tarifa.setTipoCobro(tipo);
            assertDoesNotThrow(tarifa::validarTipoCobroPermitido);
        }
        tarifa.setTipoCobro("por_club");
        assertThrows(IllegalArgumentException.class, tarifa::validarTipoCobroPermitido);
    }
}

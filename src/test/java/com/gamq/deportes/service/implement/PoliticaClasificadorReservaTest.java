package com.gamq.deportes.service.implement;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PoliticaClasificadorReservaTest {
    @Test void clasificaPuntualesYRezagadasPorNombre() {
        for (String tipo : new String[]{"puntual", "puntual_resagada"}) {
            for (String nombre : new String[]{"RESERVA CAMPOS DEPORTIVOS POR EVENTO", "RESERVA CAMPOS DEPORTIVOS POR HORA", "RESERVA CAMPOS DEPORTIVOS POR PERSONA"})
                assertTrue(PoliticaClasificadorReserva.permite(tipo, nombre));
            for (String nombre : new String[]{"RESERVA CAMPOS DEPORTIVOS POR MENSUALIDAD", "RESERVA CAMPOS DEPORTIVOS POR CLUB DEPORTIVO", "otro"})
                assertFalse(PoliticaClasificadorReserva.permite(tipo, nombre));
        }
    }
    @Test void recurrentesSoloUsanMensualidad() {
        assertTrue(PoliticaClasificadorReserva.permite("recurrente", "reserva campos deportivos por mensualidad"));
        assertFalse(PoliticaClasificadorReserva.permite("recurrente", "RESERVA CAMPOS DEPORTIVOS POR EVENTO"));
        assertFalse(PoliticaClasificadorReserva.permite("recurrente", "RESERVA CAMPOS DEPORTIVOS POR CLUB DEPORTIVO"));
        assertFalse(PoliticaClasificadorReserva.permite("recurrente", null));
        assertFalse(PoliticaClasificadorReserva.permite(null, "RESERVA CAMPOS DEPORTIVOS POR MENSUALIDAD"));
    }
}

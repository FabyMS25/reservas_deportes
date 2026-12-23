package com.gamq.deportes.service.implement;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ValidacionObservacionTest {
    @Test void aceptaSoloTextosDeDiezHastaQuinientosCaracteres() {
        assertThrows(IllegalArgumentException.class, () -> ValidacionObservacion.validar(null));
        assertThrows(IllegalArgumentException.class, () -> ValidacionObservacion.validar(" 123456789 "));
        assertDoesNotThrow(() -> ValidacionObservacion.validar("1234567890"));
        assertDoesNotThrow(() -> ValidacionObservacion.validar("x".repeat(500)));
        assertThrows(IllegalArgumentException.class, () -> ValidacionObservacion.validar("x".repeat(501)));
    }
}

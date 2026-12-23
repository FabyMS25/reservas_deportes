package com.gamq.deportes.audit;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ReservaAuditoriaSnapshotTest {
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void serializesSpecialCharactersAndDiffsAsValidJson() throws Exception {
        String before = ReservaAuditoriaSnapshot.of("observaciones", "Cancha \"A\"\nmañana");
        String after = ReservaAuditoriaSnapshot.of("observaciones", "Cancha \"B\"\nmañana");

        var changes = objectMapper.readTree(ReservaAuditoriaSnapshot.change(before, after));

        assertEquals("Cancha \"A\"\nmañana", changes.path("anterior").path("observaciones").asText());
        assertEquals("Cancha \"B\"\nmañana", changes.path("nuevo").path("observaciones").asText());
    }
}

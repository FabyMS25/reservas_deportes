package com.gamq.deportes.audit;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

public final class ReservaAuditoriaSnapshot {
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private ReservaAuditoriaSnapshot() {
    }

    public static String of(Object... fields) {
        if (fields.length % 2 != 0) {
            throw new IllegalArgumentException("Audit snapshot fields must be key/value pairs");
        }

        ObjectNode snapshot = MAPPER.createObjectNode();
        for (int i = 0; i < fields.length; i += 2) {
            if (!(fields[i] instanceof String)) {
                throw new IllegalArgumentException("Audit snapshot keys must be strings");
            }
            String key = (String) fields[i];
            Object value = fields[i + 1];
            if (value == null) {
                snapshot.putNull(key);
            } else if (value instanceof JsonNode) {
                snapshot.set(key, (JsonNode) value);
            } else {
                snapshot.put(key, String.valueOf(value));
            }
        }
        return snapshot.toString();
    }

    public static String change(String before, String after) {
        ObjectNode change = MAPPER.createObjectNode();
        change.set("anterior", parse(before));
        change.set("nuevo", parse(after));
        return change.toString();
    }

    private static JsonNode parse(String snapshot) {
        try {
            JsonNode parsed = MAPPER.readTree(snapshot);
            if (parsed == null || !parsed.isObject()) {
                throw new IllegalArgumentException("Audit snapshot must be a JSON object");
            }
            return parsed;
        } catch (java.io.IOException exception) {
            throw new IllegalArgumentException("Audit snapshot is not valid JSON", exception);
        }
    }
}

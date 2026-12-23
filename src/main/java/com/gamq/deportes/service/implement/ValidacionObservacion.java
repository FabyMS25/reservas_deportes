package com.gamq.deportes.service.implement;

final class ValidacionObservacion {
    private ValidacionObservacion() {}

    static void validar(String observacion) {
        String texto = observacion == null ? "" : observacion.strip();
        if (texto.length() < 10 || texto.length() > 500) {
            throw new IllegalArgumentException("La observacion debe tener entre 10 y 500 caracteres");
        }
    }
}

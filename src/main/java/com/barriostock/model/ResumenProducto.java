package com.barriostock.model;

import java.util.Locale;

/** Proyección de lectura de los campos comunes de RF2. */
public record ResumenProducto(String codigo, String tipo, String entidad, String estado) {
    public boolean coincide(String texto) {
        String criterio = texto.strip().toLowerCase(Locale.ROOT);
        return codigo.toLowerCase(Locale.ROOT).contains(criterio)
            || entidad.toLowerCase(Locale.ROOT).contains(criterio);
    }
}

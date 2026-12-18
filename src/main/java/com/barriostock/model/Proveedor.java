package com.barriostock.model;

public record Proveedor(String identificador, String nombre, String telefono, String correo) {
    private static final String TELEFONO = "[+]?[0-9]([ -]?[0-9]){5,14}";
    private static final String USUARIO = "[A-Za-z0-9_%+-]+([.][A-Za-z0-9_%+-]+)*";
    private static final String ETIQUETA_DOMINIO = "[A-Za-z0-9]([A-Za-z0-9-]{0,61}[A-Za-z0-9])?";
    private static final String CORREO = USUARIO + "@" + ETIQUETA_DOMINIO
            + "([.]" + ETIQUETA_DOMINIO + ")*[.][A-Za-z]{2,63}";

    public Proveedor {
        identificador = texto(identificador, "Identificador del proveedor");
        nombre = texto(nombre, "Nombre del proveedor");
        telefono = texto(telefono, "Teléfono");
        correo = texto(correo, "Correo");
        if (!telefono.matches(TELEFONO))
            throw new IllegalArgumentException("Teléfono inválido. Usa de 6 a 15 dígitos, por ejemplo +56 9 0000 0000.");
        if (!correo.matches(CORREO))
            throw new IllegalArgumentException("Correo inválido. Usa un formato como ventas@ejemplo.cl.");
    }

    static String texto(String valor, String campo) {
        if (valor == null || valor.isBlank() || valor.strip().length() > 255)
            throw new IllegalArgumentException(campo + " requiere entre 1 y 255 caracteres.");
        return valor.strip();
    }

    @Override public String toString() { return nombre + " · " + identificador; }
}

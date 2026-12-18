package com.barriostock.model;

public record Proveedor(String identificador, String nombre, String telefono, String correo) {
    public Proveedor {
        identificador = texto(identificador, "Identificador del proveedor");
        nombre = texto(nombre, "Nombre del proveedor");
        telefono = texto(telefono, "Teléfono");
        correo = texto(correo, "Correo");
        if (!telefono.matches("[+]?[0-9 ()-]*[0-9][0-9 ()-]*"))
            throw new IllegalArgumentException("Revisa el teléfono del proveedor.");
        if (!correo.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+"))
            throw new IllegalArgumentException("Ingresa un correo válido.");
    }

    static String texto(String valor, String campo) {
        if (valor == null || valor.isBlank() || valor.strip().length() > 255)
            throw new IllegalArgumentException(campo + " requiere entre 1 y 255 caracteres.");
        return valor.strip();
    }

    @Override public String toString() { return nombre + " · " + identificador; }
}
